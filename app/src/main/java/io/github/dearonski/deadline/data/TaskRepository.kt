package io.github.dearonski.deadline.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(database: DeadlineDatabase) {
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

    suspend fun saveTask(task: TaskEntity): Long =
        if (task.id == 0L) {
            tasks.insert(task)
        } else {
            tasks.update(task)
            task.id
        }

    suspend fun setStatus(id: Long, status: TaskStatus) = tasks.updateStatus(id, status)

    suspend fun deleteTask(id: Long) = tasks.deleteById(id)

    suspend fun deleteEverything() {
        tasks.deleteAll()
        subjects.deleteAll()
    }
}
