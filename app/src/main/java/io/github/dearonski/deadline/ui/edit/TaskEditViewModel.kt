package io.github.dearonski.deadline.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dearonski.deadline.data.ReminderOffset
import io.github.dearonski.deadline.data.SubjectEntity
import io.github.dearonski.deadline.data.TaskEntity
import io.github.dearonski.deadline.data.TaskRepository
import io.github.dearonski.deadline.ui.format.toEpochMillis
import io.github.dearonski.deadline.ui.format.toLocalDateTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class TaskForm(
    val title: String = "",
    val subjectId: Long? = null,
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val reminder: ReminderOffset = ReminderOffset.HOURS_3,
    val note: String = "",
    val titleError: String? = null,
    val subjectError: String? = null,
    val dateError: String? = null,
    val timeError: String? = null,
) {
    val hasErrors: Boolean
        get() = listOf(titleError, subjectError, dateError, timeError).any { it != null }

    fun validated(): TaskForm = copy(
        titleError = if (title.isBlank()) "Введите название" else null,
        subjectError = if (subjectId == null) "Выберите предмет" else null,
        dateError = if (date == null) "Выберите дату" else null,
        timeError = if (time == null) "Выберите время" else null,
    )
}

class TaskEditViewModel(
    private val taskId: Long,
    presetSubjectId: Long,
    private val repository: TaskRepository,
) : ViewModel() {
    var form by mutableStateOf(TaskForm(subjectId = presetSubjectId.takeIf { it != 0L }))
        private set
    var loaded by mutableStateOf(taskId == 0L)
        private set
    private var original: TaskEntity? = null
    private var saving = false

    val isNew: Boolean get() = taskId == 0L

    val subjects: StateFlow<List<SubjectEntity>> = repository.observeSubjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (taskId != 0L) {
            viewModelScope.launch {
                repository.getTask(taskId)?.let { task ->
                    original = task
                    val deadline = task.deadlineAt.toLocalDateTime()
                    form = TaskForm(
                        title = task.title,
                        subjectId = task.subjectId,
                        date = deadline.toLocalDate(),
                        time = deadline.toLocalTime(),
                        reminder = task.reminder,
                        note = task.note,
                    )
                }
                loaded = true
            }
        }
    }

    fun onTitleChange(value: String) {
        form = form.copy(title = value, titleError = null)
    }

    fun onSubjectSelected(id: Long) {
        form = form.copy(subjectId = id, subjectError = null)
    }

    fun onDateSelected(date: LocalDate) {
        form = form.copy(date = date, dateError = null)
    }

    fun onTimeSelected(time: LocalTime) {
        form = form.copy(time = time, timeError = null)
    }

    fun onReminderSelected(reminder: ReminderOffset) {
        form = form.copy(reminder = reminder)
    }

    fun onNoteChange(value: String) {
        form = form.copy(note = value)
    }

    fun addSubject(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { onSubjectSelected(repository.findOrCreateSubject(name)) }
    }

    fun save(onSaved: () -> Unit) {
        val checked = form.validated()
        form = checked
        if (checked.hasErrors || saving) return
        saving = true
        viewModelScope.launch {
            val deadlineAt = LocalDateTime.of(checked.date!!, checked.time!!).toEpochMillis()
            val base = original ?: TaskEntity(subjectId = checked.subjectId!!, title = "", deadlineAt = deadlineAt)
            repository.saveTask(
                base.copy(
                    subjectId = checked.subjectId!!,
                    title = checked.title.trim(),
                    deadlineAt = deadlineAt,
                    reminder = checked.reminder,
                    note = checked.note.trim(),
                ),
            )
            onSaved()
        }
    }
}
