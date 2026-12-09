package io.github.dearonski.deadline.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dearonski.deadline.data.TaskWithSubject
import io.github.dearonski.deadline.ui.appViewModelOf
import io.github.dearonski.deadline.ui.components.PrimaryButton
import io.github.dearonski.deadline.ui.components.SecondaryButton
import io.github.dearonski.deadline.ui.format.formatFullDeadline
import io.github.dearonski.deadline.ui.theme.Blue
import io.github.dearonski.deadline.ui.theme.Danger
import io.github.dearonski.deadline.ui.theme.InkSecondary
import io.github.dearonski.deadline.ui.theme.Sand
import io.github.dearonski.deadline.ui.theme.White
import kotlinx.coroutines.launch

val ShareError.message: String
    get() = when (this) {
        ShareError.NoServer -> "Адрес сервера обмена не задан. Укажите его в настройках."
        ShareError.InvalidCode -> "Код состоит из 6 латинских букв и цифр, например K7M2QX."
        ShareError.NotFound -> "Код не найден. Проверьте, правильно ли он введён."
        ShareError.Expired -> "Срок действия кода истёк. Попросите поделиться заданием ещё раз."
        ShareError.Network -> "Не удалось связаться с сервером. Проверьте интернет и адрес сервера в настройках."
        ShareError.LocalNetworkDenied ->
            "Сервер находится в локальной сети, а доступ к ней не разрешён. " +
                "Включите «Устройства поблизости» в настройках приложения."
        is ShareError.Server -> "Сервер ответил ошибкой. Попробуйте ещё раз позже."
    }

sealed interface ShareState {
    data object Loading : ShareState
    data class Ready(val shared: SharedTask) : ShareState
    data class Failed(val error: ShareError) : ShareState
}

class ShareTaskViewModel(private val client: ShareClient) : ViewModel() {
    var state by mutableStateOf<ShareState?>(null)
        private set

    fun share(item: TaskWithSubject) {
        state = ShareState.Loading
        viewModelScope.launch {
            val task = item.task
            val result = client.share(
                title = task.title,
                subject = item.subjectName,
                deadlineAt = task.deadlineAt,
                note = task.note,
            )
            state = when (result) {
                is ShareResult.Success -> ShareState.Ready(result.value)
                is ShareResult.Failure -> ShareState.Failed(result.error)
            }
        }
    }

    fun reset() {
        state = null
    }
}

@Composable
fun ShareTaskDialog(item: TaskWithSubject, onDismiss: () -> Unit) {
    val viewModel = appViewModelOf(key = "share-${item.task.id}") { ShareTaskViewModel(it.shareClient) }
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    val withLocalNetwork = rememberLocalNetworkAccess()
    LaunchedEffect(Unit) { withLocalNetwork { viewModel.share(item) } }
    val close = {
        viewModel.reset()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = close,
        containerColor = White,
        title = { Text("Поделиться заданием") },
        text = {
            when (val state = viewModel.state) {
                null, ShareState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = Blue, strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(16.dp))
                    Text("Получаем код…", style = MaterialTheme.typography.bodyLarge)
                }
                is ShareState.Failed -> Text(state.error.message, style = MaterialTheme.typography.bodyLarge, color = Danger)
                is ShareState.Ready -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Одногруппник открывает «Дедлайн», нажимает «Добавить по коду» и вводит:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(Sand, RoundedCornerShape(12.dp))
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            state.shared.code,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 6.sp,
                            color = Blue,
                        )
                    }
                    Text(
                        "Код действует до ${formatFullDeadline(state.shared.expiresAt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    PrimaryButton("Отправить", { context.sendShareText(item, state.shared) })
                    SecondaryButton(if (copied) "Код скопирован" else "Скопировать код", {
                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Код задания", state.shared.code)))
                            copied = true
                        }
                    })
                }
            }
        },
        confirmButton = {
            if (viewModel.state is ShareState.Failed) {
                TextButton({ withLocalNetwork { viewModel.share(item) } }) { Text("Повторить", color = Blue) }
            } else {
                TextButton(close) { Text("Готово", color = Blue) }
            }
        },
        dismissButton = {
            if (viewModel.state is ShareState.Failed) TextButton(close) { Text("Закрыть", color = InkSecondary) }
        },
    )
}

private fun Context.sendShareText(item: TaskWithSubject, shared: SharedTask) {
    val text = "Задание «${item.task.title}» (${item.subjectName}), срок — ${formatFullDeadline(item.task.deadlineAt)}.\n" +
        "Добавьте его в «Дедлайн» по коду ${shared.code}. Код действует до ${formatFullDeadline(shared.expiresAt)}."
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, "Поделиться заданием"))
}
