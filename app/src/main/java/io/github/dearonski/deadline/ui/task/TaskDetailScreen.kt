package io.github.dearonski.deadline.ui.task

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.dearonski.deadline.R
import io.github.dearonski.deadline.share.ShareTaskDialog
import io.github.dearonski.deadline.data.TaskRepository
import io.github.dearonski.deadline.data.TaskStatus
import io.github.dearonski.deadline.data.TaskWithSubject
import io.github.dearonski.deadline.ui.appViewModel
import io.github.dearonski.deadline.ui.components.AppIconButton
import io.github.dearonski.deadline.ui.components.ChoiceRow
import io.github.dearonski.deadline.ui.components.DeadlineCard
import io.github.dearonski.deadline.ui.components.InfoRow
import io.github.dearonski.deadline.ui.components.PrimaryButton
import io.github.dearonski.deadline.ui.components.ScreenPadding
import io.github.dearonski.deadline.ui.components.SecondaryButton
import io.github.dearonski.deadline.ui.components.TopBar
import io.github.dearonski.deadline.ui.components.UrgencyChip
import io.github.dearonski.deadline.ui.format.formatFullDeadline
import io.github.dearonski.deadline.ui.format.formatReminder
import io.github.dearonski.deadline.ui.format.label
import io.github.dearonski.deadline.ui.format.urgencyOf
import io.github.dearonski.deadline.ui.minuteTicker
import io.github.dearonski.deadline.ui.theme.Danger
import io.github.dearonski.deadline.ui.theme.InkSecondary
import io.github.dearonski.deadline.ui.theme.White
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TaskDetailState(
    val loaded: Boolean = false,
    val task: TaskWithSubject? = null,
    val now: Long = System.currentTimeMillis(),
)

class TaskDetailViewModel(
    private val taskId: Long,
    private val repository: TaskRepository,
) : ViewModel() {
    val state: StateFlow<TaskDetailState> =
        combine(repository.observeTask(taskId), minuteTicker()) { task, now ->
            TaskDetailState(loaded = true, task = task, now = now)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskDetailState())

    fun setStatus(status: TaskStatus) {
        viewModelScope.launch { repository.setStatus(taskId, status) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            onDeleted()
        }
    }
}

@Composable
fun TaskDetailScreen(
    taskId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    val viewModel = appViewModel(key = "task-$taskId") { TaskDetailViewModel(taskId, it) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    val item = state.task

    Column(Modifier.fillMaxSize()) {
        TopBar(title = "Задача", onBack = onBack) {
            if (item != null) {
                AppIconButton(R.drawable.ic_share, "Поделиться", { sharing = true })
                AppIconButton(R.drawable.ic_edit, "Изменить", onEdit)
                AppIconButton(R.drawable.ic_trash, "Удалить", { confirmDelete = true })
            }
        }
        if (item == null) {
            if (state.loaded) {
                Text(
                    "Задача не найдена",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkSecondary,
                    modifier = Modifier.padding(ScreenPadding),
                )
            }
            return@Column
        }
        val task = item.task
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
        ) {
            Text(item.subjectName, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
            Spacer(Modifier.height(8.dp))
            Text(task.title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            UrgencyChip(urgencyOf(task.deadlineAt, task.status, state.now))
            Spacer(Modifier.height(20.dp))
            DeadlineCard {
                InfoRow(R.drawable.ic_calendar, "Срок сдачи", formatFullDeadline(task.deadlineAt))
                InfoRow(R.drawable.ic_bell, "Напоминание", formatReminder(task.deadlineAt, task.reminder))
            }
            Spacer(Modifier.height(24.dp))
            Text("Статус", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            ChoiceRow(
                options = TaskStatus.entries,
                selected = task.status,
                label = { it.label },
                onSelect = viewModel::setStatus,
            )
            if (task.note.isNotBlank()) {
                Spacer(Modifier.height(24.dp))
                Text("Заметка", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                DeadlineCard { Text(task.note, style = MaterialTheme.typography.bodyLarge) }
            }
            Spacer(Modifier.height(32.dp))
        }
        Column(Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp)) {
            if (task.status == TaskStatus.DONE) {
                SecondaryButton("Вернуть в работу", { viewModel.setStatus(TaskStatus.IN_PROGRESS) })
            } else {
                PrimaryButton("Отметить сданным", { viewModel.setStatus(TaskStatus.DONE) })
            }
        }
    }

    if (sharing && item != null) {
        ShareTaskDialog(item, onDismiss = { sharing = false })
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = White,
            title = { Text("Удалить задачу?") },
            text = { Text("Задача и её напоминание будут удалены без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(onBack)
                }) { Text("Удалить", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена", color = InkSecondary) }
            },
        )
    }
}
