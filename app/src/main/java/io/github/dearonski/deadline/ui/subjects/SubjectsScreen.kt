package io.github.dearonski.deadline.ui.subjects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.dearonski.deadline.R
import io.github.dearonski.deadline.data.SubjectWithActiveCount
import io.github.dearonski.deadline.data.TaskRepository
import io.github.dearonski.deadline.ui.appViewModel
import io.github.dearonski.deadline.ui.components.DeadlineCard
import io.github.dearonski.deadline.ui.components.EmptyState
import io.github.dearonski.deadline.ui.components.FieldError
import io.github.dearonski.deadline.ui.components.InputField
import io.github.dearonski.deadline.ui.components.PrimaryButton
import io.github.dearonski.deadline.ui.components.ScreenPadding
import io.github.dearonski.deadline.ui.components.ScreenTitle
import io.github.dearonski.deadline.ui.format.pluralRu
import io.github.dearonski.deadline.ui.theme.Blue
import io.github.dearonski.deadline.ui.theme.InkSecondary
import io.github.dearonski.deadline.ui.theme.White
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SubjectsViewModel(private val repository: TaskRepository) : ViewModel() {
    val subjects: StateFlow<List<SubjectWithActiveCount>?> = repository.observeSubjectsWithActiveCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun addSubject(name: String, onResult: (error: String?) -> Unit) {
        if (name.isBlank()) {
            onResult("Введите название предмета")
            return
        }
        viewModelScope.launch {
            if (repository.subjectExists(name)) {
                onResult("Такой предмет уже есть")
            } else {
                repository.findOrCreateSubject(name)
                onResult(null)
            }
        }
    }
}

fun activeTasksText(count: Int): String =
    if (count == 0) "Нет активных задач" else "$count ${pluralRu(count, "активная задача", "активные задачи", "активных задач")}"

@Composable
fun SubjectsScreen(onOpenSubject: (Long) -> Unit) {
    val viewModel = appViewModel { SubjectsViewModel(it) }
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val list = subjects.orEmpty()
            item {
                ScreenTitle(
                    title = "Предметы",
                    subtitle = "${list.size} ${pluralRu(list.size, "предмет", "предмета", "предметов")} в этом семестре",
                )
            }
            if (subjects != null && list.isEmpty()) {
                item { EmptyState("Добавьте дисциплины семестра, чтобы распределять по ним задания.") }
            }
            items(list, key = { it.id }) { subject ->
                SubjectCard(subject) { onOpenSubject(subject.id) }
            }
        }
        PrimaryButton(
            text = "+ Добавить предмет",
            onClick = { showAddDialog = true },
            modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp),
        )
    }

    if (showAddDialog) {
        AddSubjectDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, setError ->
                viewModel.addSubject(name) { error ->
                    if (error == null) showAddDialog = false else setError(error)
                }
            },
        )
    }
}

@Composable
private fun SubjectCard(subject: SubjectWithActiveCount, onClick: () -> Unit) {
    DeadlineCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
            Icon(painterResource(R.drawable.ic_subjects), contentDescription = null, tint = InkSecondary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(subject.name, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    activeTasksText(subject.activeCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                )
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = InkSecondary)
        }
    }
}

@Composable
fun AddSubjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, setError: (String) -> Unit) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text("Новый предмет") },
        text = {
            Column {
                InputField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    placeholder = "Например, Базы данных",
                    isError = error != null,
                )
                FieldError(error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) { error = it } }) { Text("Добавить", color = Blue) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = InkSecondary) }
        },
    )
}
