package io.github.dearonski.deadline.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.dearonski.deadline.R
import io.github.dearonski.deadline.data.TaskRepository
import io.github.dearonski.deadline.data.TaskStatus
import io.github.dearonski.deadline.ui.TaskItem
import io.github.dearonski.deadline.ui.appViewModel
import io.github.dearonski.deadline.ui.components.AppIconButton
import io.github.dearonski.deadline.ui.components.DeadlineCard
import io.github.dearonski.deadline.ui.components.EmptyState
import io.github.dearonski.deadline.ui.components.PrimaryButton
import io.github.dearonski.deadline.ui.components.ScreenPadding
import io.github.dearonski.deadline.ui.components.ScreenTitle
import io.github.dearonski.deadline.ui.components.SectionHeader
import io.github.dearonski.deadline.ui.components.TaskCard
import io.github.dearonski.deadline.ui.format.currentWeekRange
import io.github.dearonski.deadline.ui.format.formatDayHeader
import io.github.dearonski.deadline.ui.minuteTicker
import io.github.dearonski.deadline.ui.theme.Blue
import io.github.dearonski.deadline.ui.theme.InkSecondary
import io.github.dearonski.deadline.ui.theme.Sand
import io.github.dearonski.deadline.ui.toItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class TodayUiState(
    val loaded: Boolean = false,
    val now: Long = System.currentTimeMillis(),
    val tasks: List<TaskItem> = emptyList(),
    val weekDone: Int = 0,
    val weekTotal: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(repository: TaskRepository) : ViewModel() {
    private val ticker = minuteTicker()

    private val week = ticker
        .map { currentWeekRange(it) }
        .distinctUntilChanged()
        .flatMapLatest { range -> repository.observeTasksBetween(range.first, range.last + 1) }

    val state: StateFlow<TodayUiState> =
        combine(repository.observeActiveTasks(), week, ticker) { active, weekTasks, now ->
            TodayUiState(
                loaded = true,
                now = now,
                tasks = active.map { it.toItem(now) },
                weekDone = weekTasks.count { it.status == TaskStatus.DONE },
                weekTotal = weekTasks.size,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())
}

@Composable
fun TodayScreen(
    onOpenTask: (Long) -> Unit,
    onAddTask: () -> Unit,
    onOpenAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onImport: () -> Unit,
) {
    val viewModel = appViewModel { TodayViewModel(it) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenTitle(title = "Дедлайн", subtitle = formatDayHeader(state.now)) {
                    AppIconButton(R.drawable.ic_key, "Добавить по коду", onImport, tint = InkSecondary)
                    AppIconButton(R.drawable.ic_settings, "Настройки", onOpenSettings, tint = InkSecondary)
                }
            }
            item { WeekProgressCard(done = state.weekDone, total = state.weekTotal) }
            item { SectionHeader("Ближайшие дедлайны", actionLabel = "Все", onAction = onOpenAll) }
            if (state.loaded && state.tasks.isEmpty()) {
                item { EmptyState("Несданных заданий нет. Добавьте первое — кнопка внизу.") }
            }
            items(state.tasks, key = { it.id }) { item ->
                TaskCard(item) { onOpenTask(item.id) }
            }
        }
        PrimaryButton(
            text = "+ Добавить задачу",
            onClick = onAddTask,
            modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp),
        )
    }
}

@Composable
private fun WeekProgressCard(done: Int, total: Int) {
    DeadlineCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("На этой неделе", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text("$done / $total", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(12.dp))
        val fraction = if (total == 0) 0f else done.toFloat() / total
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Sand),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Blue),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (total == 0) "Сроков на этой неделе нет" else "Сдано $done, осталось ${total - done}",
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
        )
    }
}
