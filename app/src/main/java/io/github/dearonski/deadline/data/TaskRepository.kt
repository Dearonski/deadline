package io.github.dearonski.deadline.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(database: DeadlineDatabase) {
    private val subjects = database.subjectDao()
    private val tasks = database.taskDao()

    fun observeActiveTasks(): Flow<List<TaskWithSubject>> = tasks.observeActive()

    fun observeDoneTasks(): Flow<List<TaskWithSubject>> = tasks.observeDone()

    fun observeTask(id: Long): Flow<TaskWithSubject?> = tasks.observeById(id)

    fun observeSubjects(): Flow<List<SubjectEntity>> = subjects.observeAll()

    fun observeSubjectsWithActiveCount(): Flow<List<SubjectWithActiveCount>> =
        subjects.observeWithActiveCount()

    suspend fun addSubjectIfAbsent(name: String): Boolean {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty())
        if (subjects.findByName(trimmed) != null) return false
        subjects.insert(SubjectEntity(name = trimmed))
        return true
    }

    suspend fun getTask(id: Long): TaskEntity? = tasks.getById(id)

    suspend fun saveTask(task: TaskEntity): Long =
        if (task.id == 0L) {
            tasks.insert(task)
        } else {
            tasks.update(task)
            task.id
        }

    suspend fun setStatus(id: Long, status: TaskStatus) = tasks.updateStatus(id, status)

    suspend fun deleteTask(id: Long) = tasks.deleteById(id)
}
