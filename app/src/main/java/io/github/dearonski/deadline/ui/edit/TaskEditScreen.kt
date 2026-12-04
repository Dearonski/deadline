package io.github.dearonski.deadline.ui.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dearonski.deadline.data.ReminderOffset
import io.github.dearonski.deadline.data.SubjectEntity
import io.github.dearonski.deadline.ui.appViewModel
import io.github.dearonski.deadline.ui.components.FieldError
import io.github.dearonski.deadline.ui.components.FieldLabel
import io.github.dearonski.deadline.ui.components.InputField
import io.github.dearonski.deadline.ui.components.OptionRow
import io.github.dearonski.deadline.ui.components.PrimaryButton
import io.github.dearonski.deadline.ui.components.ScreenPadding
import io.github.dearonski.deadline.ui.components.SecondaryButton
import io.github.dearonski.deadline.ui.components.SelectorField
import io.github.dearonski.deadline.ui.components.TopBar
import io.github.dearonski.deadline.ui.format.formatDate
import io.github.dearonski.deadline.ui.format.formatTime
import io.github.dearonski.deadline.ui.format.label
import io.github.dearonski.deadline.ui.settings.rememberNotificationPermissionRequest
import io.github.dearonski.deadline.ui.theme.Blue
import io.github.dearonski.deadline.ui.theme.InkSecondary
import io.github.dearonski.deadline.ui.theme.White
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun TaskEditScreen(taskId: Long, presetSubjectId: Long, onDone: () -> Unit) {
    val viewModel = appViewModel(key = "edit-$taskId-$presetSubjectId") {
        TaskEditViewModel(taskId, presetSubjectId, it)
    }
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val form = viewModel.form
    var picker by remember { mutableStateOf<Picker?>(null) }
    val requestNotifications = rememberNotificationPermissionRequest { onDone() }
    val save = {
        viewModel.save {
            val asked = form.reminder != ReminderOffset.NONE && requestNotifications()
            if (!asked) onDone()
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(title = if (viewModel.isNew) "Новая задача" else "Изменить задачу", onBack = onDone)
        if (!viewModel.loaded) return@Column
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
        ) {
            Text("Поля со звёздочкой обязательны.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)

            FieldLabel("Название *")
            InputField(
                value = form.title,
                onValueChange = viewModel::onTitleChange,
                placeholder = "Например, Лабораторная работа № 3",
                isError = form.titleError != null,
            )
            FieldError(form.titleError)

            FieldLabel("Предмет *")
            SelectorField(
                value = subjects.firstOrNull { it.id == form.subjectId }?.name,
                placeholder = "Выберите предмет",
                onClick = { picker = Picker.Subject },
                isError = form.subjectError != null,
            )
            FieldError(form.subjectError)

            Row {
                Column(Modifier.weight(1f)) {
                    FieldLabel("Дата *")
                    SelectorField(
                        value = form.date?.let(::formatDate),
                        placeholder = "ДД.ММ.ГГГГ",
                        onClick = { picker = Picker.Date },
                        isError = form.dateError != null,
                        showChevron = false,
                    )
                    FieldError(form.dateError)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    FieldLabel("Время *")
                    SelectorField(
                        value = form.time?.let(::formatTime),
                        placeholder = "ЧЧ:ММ",
                        onClick = { picker = Picker.Time },
                        isError = form.timeError != null,
                        showChevron = false,
                    )
                    FieldError(form.timeError)
                }
            }

            FieldLabel("Напоминание")
            SelectorField(value = form.reminder.label, placeholder = "", onClick = { picker = Picker.Reminder })

            FieldLabel("Заметка")
            InputField(
                value = form.note,
                onValueChange = viewModel::onNoteChange,
                placeholder = "Например, загрузить отчёт в СДО до 10:00",
                singleLine = false,
                minLines = 3,
            )

            Spacer(Modifier.height(24.dp))
            PrimaryButton("Сохранить задачу", save)
            Spacer(Modifier.height(12.dp))
            SecondaryButton("Отмена", onDone)
            Spacer(Modifier.height(24.dp))
        }
    }

    when (picker) {
        Picker.Subject -> SubjectPickerDialog(
            subjects = subjects,
            selectedId = form.subjectId,
            onSelect = {
                viewModel.onSubjectSelected(it)
                picker = null
            },
            onCreate = {
                viewModel.addSubject(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
        Picker.Date -> DateDialog(
            initial = form.date,
            onConfirm = {
                viewModel.onDateSelected(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
        Picker.Time -> TimeDialog(
            initial = form.time,
            onConfirm = {
                viewModel.onTimeSelected(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
        Picker.Reminder -> ReminderDialog(
            selected = form.reminder,
            onSelect = {
                viewModel.onReminderSelected(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}

private enum class Picker { Subject, Date, Time, Reminder }

@Composable
private fun SubjectPickerDialog(
    subjects: List<SubjectEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text("Предмет") },
        text = {
            Column {
                if (subjects.isEmpty()) {
                    Text(
                        "Предметов пока нет — добавьте первый ниже.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 280.dp)) {
                        items(subjects, key = { it.id }) { subject ->
                            OptionRow(subject.name, subject.id == selectedId) { onSelect(subject.id) }
                        }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                InputField(value = newName, onValueChange = { newName = it }, placeholder = "Новый предмет")
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(newName) }, enabled = newName.isNotBlank()) {
                Text("Добавить", color = if (newName.isNotBlank()) Blue else InkSecondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть", color = InkSecondary) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(initial: LocalDate?, onConfirm: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onConfirm(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
            }) { Text("Готово", color = Blue) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = InkSecondary) }
        },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: LocalTime?, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val start = initial ?: LocalTime.of(18, 0)
    val state = rememberTimePickerState(initialHour = start.hour, initialMinute = start.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text("Время сдачи") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text("Готово", color = Blue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = InkSecondary) }
        },
    )
}

@Composable
private fun ReminderDialog(
    selected: ReminderOffset,
    onSelect: (ReminderOffset) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text("Напоминание") },
        text = {
            Column {
                ReminderOffset.entries.forEach { option ->
                    OptionRow(option.label, option == selected) { onSelect(option) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть", color = InkSecondary) }
        },
    )
}
