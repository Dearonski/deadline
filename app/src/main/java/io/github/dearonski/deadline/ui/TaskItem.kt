package io.github.dearonski.deadline.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.dearonski.deadline.DeadlineApplication
import io.github.dearonski.deadline.data.TaskRepository
import io.github.dearonski.deadline.data.TaskWithSubject
import io.github.dearonski.deadline.ui.format.Urgency
import io.github.dearonski.deadline.ui.format.formatCardDeadline
import io.github.dearonski.deadline.ui.format.urgencyOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class TaskItem(
    val id: Long,
    val title: String,
    val subjectName: String,
    val deadlineText: String,
    val urgency: Urgency,
)

fun TaskWithSubject.toItem(now: Long) = TaskItem(
    id = task.id,
    title = task.title,
    subjectName = subjectName,
    deadlineText = formatCardDeadline(task.deadlineAt, now),
    urgency = urgencyOf(task.deadlineAt, task.status, now),
)

// Re-emits on every minute boundary so "Сегодня" turns into "Просрочено" without reopening the screen.
fun minuteTicker(): Flow<Long> = flow {
    while (true) {
        val now = System.currentTimeMillis()
        emit(now)
        delay(60_000 - now % 60_000)
    }
}

@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (TaskRepository) -> VM,
): VM = appViewModelOf(key) { create(it.repository) }

@Composable
inline fun <reified VM : ViewModel> appViewModelOf(
    key: String? = null,
    crossinline create: (DeadlineApplication) -> VM,
): VM {
    val app = LocalContext.current.applicationContext as DeadlineApplication
    return viewModel(key = key) { create(app) }
}
