package io.github.dearonski.deadline.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.dearonski.deadline.data.TaskRepository
import io.github.dearonski.deadline.data.TaskStatus
import io.github.dearonski.deadline.data.TaskWithSubject
import io.github.dearonski.deadline.ui.TaskItem
import io.github.dearonski.deadline.ui.appViewModel
import io.github.dearonski.deadline.ui.components.EmptyState
import io.github.dearonski.deadline.ui.components.PrimaryButton
import io.github.dearonski.deadline.ui.components.ScreenPadding
import io.github.dearonski.deadline.ui.components.SectionHeader
import io.github.dearonski.deadline.ui.components.TaskCard
import io.github.dearonski.deadline.ui.components.TopBar
import io.github.dearonski.deadline.ui.minuteTicker
import io.github.dearonski.deadline.ui.toItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class TaskListState(
    val loaded: Boolean = false,
    val title: String = "",
    val active: List<TaskItem> = emptyList(),
    val done: List<TaskItem> = emptyList(),
)

class TaskListViewModel(subjectId: Long, repository: TaskRepository) : ViewModel() {
    private val tasks: Flow<List<TaskWithSubject>> =
        if (subjectId == 0L) {
            combine(repository.observeActiveTasks(), repository.observeDoneTasks()) { active, done -> active + done }
        } else {
            repository.observeTasksOfSubject(subjectId)
        }

    private val title: Flow<String> =
        if (subjectId == 0L) flowOf("Все задачи") else repository.observeSubject(subjectId).map { it?.name ?: "Предмет" }

    val state: StateFlow<TaskListState> = combine(tasks, title, minuteTicker()) { all, title, now ->
        val (done, active) = all.partition { it.task.status == TaskStatus.DONE }
        TaskListState(
            loaded = true,
            title = title,
            active = active.sortedBy { it.task.deadlineAt }.map { it.toItem(now) },
            done = done.sortedByDescending { it.task.deadlineAt }.map { it.toItem(now) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskListState())
}

@Composable
fun TaskListScreen(
    subjectId: Long,
    onBack: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onAddTask: () -> Unit,
) {
    val viewModel = appViewModel(key = "list-$subjectId") { TaskListViewModel(subjectId, it) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        TopBar(title = state.title, onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.loaded && state.active.isEmpty() && state.done.isEmpty()) {
                item { EmptyState("Здесь пока нет заданий.") }
            }
            if (state.active.isNotEmpty()) {
                item { SectionHeader("Активные") }
                items(state.active, key = { it.id }) { item -> TaskCard(item) { onOpenTask(item.id) } }
            }
            if (state.done.isNotEmpty()) {
                item { SectionHeader("Сданные") }
                items(state.done, key = { it.id }) { item -> TaskCard(item) { onOpenTask(item.id) } }
            }
        }
        if (subjectId != 0L) {
            PrimaryButton(
                text = "+ Добавить задачу",
                onClick = onAddTask,
                modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp),
            )
        }
    }
}
