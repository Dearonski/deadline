package io.github.dearonski.deadline.data

import kotlinx.coroutines.flow.Flow

interface Reminders {
    fun sync(task: TaskEntity)
    fun cancel(taskId: Long)
}

class TaskRepository(
    database: DeadlineDatabase,
    private val reminders: Reminders,
) {
    private val subjects = database.subjectDao()
    private val tasks = database.taskDao()

    fun observeActiveTasks(): Flow<List<TaskWithSubject>> = tasks.observeActive()

    fun observeDoneTasks(): Flow<List<TaskWithSubject>> = tasks.observeDone()

    fun observeTask(id: Long): Flow<TaskWithSubject?> = tasks.observeById(id)

    fun observeTasksOfSubject(subjectId: Long): Flow<List<TaskWithSubject>> =
        tasks.observeBySubject(subjectId)

    fun observeTasksBetween(from: Long, to: Long): Flow<List<TaskEntity>> =
        tasks.observeBetween(from, to)

    fun observeSubjects(): Flow<List<SubjectEntity>> = subjects.observeAll()

    fun observeSubject(id: Long): Flow<SubjectEntity?> = subjects.observeById(id)

    fun observeSubjectsWithActiveCount(): Flow<List<SubjectWithActiveCount>> =
        subjects.observeWithActiveCount()

    suspend fun subjectExists(name: String): Boolean = subjects.findByName(name.trim()) != null

    suspend fun findOrCreateSubject(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty())
        return subjects.findByName(trimmed)?.id ?: subjects.insert(SubjectEntity(name = trimmed))
    }

    suspend fun getTask(id: Long): TaskEntity? = tasks.getById(id)

    suspend fun getTaskWithSubject(id: Long): TaskWithSubject? = tasks.getWithSubject(id)

    suspend fun findSameTask(subjectName: String, title: String, deadlineAt: Long): Long? =
        tasks.findSame(subjectName.trim(), title.trim(), deadlineAt)

    suspend fun saveTask(task: TaskEntity): Long {
        val id = if (task.id == 0L) tasks.insert(task) else task.id.also { tasks.update(task) }
        reminders.sync(task.copy(id = id))
        return id
    }

    suspend fun setStatus(id: Long, status: TaskStatus) {
        tasks.updateStatus(id, status)
        tasks.getById(id)?.let(reminders::sync)
    }

    suspend fun deleteTask(id: Long) {
        reminders.cancel(id)
        tasks.deleteById(id)
    }

    suspend fun deleteEverything() {
        tasks.getAllIds().forEach(reminders::cancel)
        tasks.deleteAll()
        subjects.deleteAll()
    }

    suspend fun resyncReminders() {
        tasks.getActiveWithReminder().forEach(reminders::sync)
    }
}
