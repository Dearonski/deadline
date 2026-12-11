package io.github.dearonski.deadline.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dearonski.deadline.R
import io.github.dearonski.deadline.data.ReminderOffset
import io.github.dearonski.deadline.data.TaskEntity
import io.github.dearonski.deadline.data.TaskRepository
import io.github.dearonski.deadline.data.TaskStatus
import io.github.dearonski.deadline.ui.appViewModelOf
import io.github.dearonski.deadline.ui.components.DeadlineCard
import io.github.dearonski.deadline.ui.components.FieldError
import io.github.dearonski.deadline.ui.components.FieldLabel
import io.github.dearonski.deadline.ui.components.InfoRow
import io.github.dearonski.deadline.ui.components.InputField
import io.github.dearonski.deadline.ui.components.PrimaryButton
import io.github.dearonski.deadline.ui.components.ScreenPadding
import io.github.dearonski.deadline.ui.components.SecondaryButton
import io.github.dearonski.deadline.ui.components.TopBar
import io.github.dearonski.deadline.ui.components.UrgencyChip
import io.github.dearonski.deadline.ui.format.formatFullDeadline
import io.github.dearonski.deadline.ui.format.urgencyOf
import io.github.dearonski.deadline.ui.settings.rememberNotificationPermissionRequest
import io.github.dearonski.deadline.ui.theme.InkSecondary
import kotlinx.coroutines.launch

data class ImportPreview(val shared: SharedTask, val existingTaskId: Long?)

class ImportViewModel(
    private val client: ShareClient,
    private val repository: TaskRepository,
) : ViewModel() {
    var code by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var preview by mutableStateOf<ImportPreview?>(null)
        private set

    fun onCodeChange(value: String) {
        code = value.filter { it.isLetterOrDigit() || it == '-' }.take(ShareCode.LENGTH + 1)
        error = null
    }

    fun find() {
        if (loading) return
        if (ShareCode.normalize(code) == null) {
            error = ShareError.InvalidCode.message
            return
        }
        loading = true
        viewModelScope.launch {
            when (val result = client.find(code)) {
                is ShareResult.Success -> {
                    val shared = result.value
                    preview = ImportPreview(shared, repository.findSameTask(shared.subject, shared.title, shared.deadlineAt))
                }
                is ShareResult.Failure -> error = result.error.message
            }
            loading = false
        }
    }

    fun add(onAdded: (Long) -> Unit) {
        val shared = preview?.shared ?: return
        if (loading) return
        loading = true
        viewModelScope.launch {
            val subjectId = repository.findOrCreateSubject(shared.subject)
            val id = repository.saveTask(
                TaskEntity(
                    subjectId = subjectId,
                    title = shared.title,
                    deadlineAt = shared.deadlineAt,
                    status = TaskStatus.NOT_STARTED,
                    reminder = ReminderOffset.HOURS_3,
                    note = shared.note,
                ),
            )
            loading = false
            onAdded(id)
        }
    }

    fun anotherCode() {
        preview = null
        code = ""
        error = null
    }
}

@Composable
fun ImportScreen(onBack: () -> Unit, onOpenTask: (Long) -> Unit) {
    val viewModel = appViewModelOf { ImportViewModel(it.shareClient, it.repository) }
    var addedId by remember { mutableStateOf<Long?>(null) }
    val requestNotifications = rememberNotificationPermissionRequest { addedId?.let(onOpenTask) }
    val preview = viewModel.preview
    val withLocalNetwork = rememberLocalNetworkAccess()
    val find = { withLocalNetwork { viewModel.find() } }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(title = "Добавить по коду", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (preview == null) {
                Text(
                    "Введите код, которым с вами поделились. Задание добавится в ваш список копией: " +
                        "статус и напоминание у каждого свои.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                )
                Column {
                    FieldLabel("Код")
                    InputField(
                        value = viewModel.code,
                        onValueChange = viewModel::onCodeChange,
                        placeholder = "Например, K7M2QX",
                        isError = viewModel.error != null,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Search,
                        ),
                        keyboardActions = KeyboardActions(onSearch = { find() }),
                        visualTransformation = UppercaseTransformation,
                    )
                    FieldError(viewModel.error)
                }
            } else {
                SharedTaskCard(preview.shared)
                if (preview.existingTaskId != null) {
                    Text(
                        "Это задание уже есть в вашем списке.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                    )
                }
            }
        }
        Column(
            Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                preview == null -> PrimaryButton(
                    if (viewModel.loading) "Ищем задание…" else "Найти задание",
                    find,
                    enabled = !viewModel.loading,
                )
                preview.existingTaskId != null -> {
                    PrimaryButton("Открыть задание", { onOpenTask(preview.existingTaskId) })
                    SecondaryButton("Ввести другой код", viewModel::anotherCode)
                }
                else -> {
                    PrimaryButton("Добавить к себе", {
                        viewModel.add { id ->
                            addedId = id
                            if (!requestNotifications()) onOpenTask(id)
                        }
                    }, enabled = !viewModel.loading)
                    SecondaryButton("Ввести другой код", viewModel::anotherCode)
                }
            }
        }
    }
}

// Uppercasing in onValueChange fights the keyboard's composing text and drops letters, so only the display changes.
private object UppercaseTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString) =
        TransformedText(AnnotatedString(text.text.uppercase()), OffsetMapping.Identity)
}

@Composable
private fun SharedTaskCard(shared: SharedTask) {
    DeadlineCard {
        Text(shared.subject, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        Spacer(Modifier.height(6.dp))
        Text(shared.title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        UrgencyChip(urgencyOf(shared.deadlineAt, TaskStatus.NOT_STARTED, System.currentTimeMillis()))
        Spacer(Modifier.height(12.dp))
        InfoRow(R.drawable.ic_calendar, "Срок сдачи", formatFullDeadline(shared.deadlineAt))
        InfoRow(R.drawable.ic_bell, "Напоминание", "За 3 часа — можно изменить после добавления")
        if (shared.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(shared.note, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
