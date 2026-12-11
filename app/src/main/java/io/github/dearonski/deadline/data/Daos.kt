package io.github.dearonski.deadline.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

private const val SELECT_TASK_WITH_SUBJECT =
    "SELECT tasks.*, subjects.name AS subjectName FROM tasks " +
        "INNER JOIN subjects ON subjects.id = tasks.subjectId"

@Dao
interface SubjectDao {
    @Query(
        "SELECT subjects.id, subjects.name, COUNT(tasks.id) AS activeCount FROM subjects " +
            "LEFT JOIN tasks ON tasks.subjectId = subjects.id AND tasks.status != 'DONE' " +
            "GROUP BY subjects.id ORDER BY subjects.name COLLATE NOCASE",
    )
    fun observeWithActiveCount(): Flow<List<SubjectWithActiveCount>>

    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :id")
    fun observeById(id: Long): Flow<SubjectEntity?>

    @Query("SELECT * FROM subjects WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): SubjectEntity?

    @Insert
    suspend fun insert(subject: SubjectEntity): Long

    @Query("DELETE FROM subjects")
    suspend fun deleteAll()
}

@Dao
interface TaskDao {
    @Query("$SELECT_TASK_WITH_SUBJECT WHERE tasks.status != 'DONE' ORDER BY tasks.deadlineAt")
    fun observeActive(): Flow<List<TaskWithSubject>>

    @Query("$SELECT_TASK_WITH_SUBJECT WHERE tasks.status = 'DONE' ORDER BY tasks.deadlineAt DESC")
    fun observeDone(): Flow<List<TaskWithSubject>>

    @Query("$SELECT_TASK_WITH_SUBJECT WHERE tasks.id = :id")
    fun observeById(id: Long): Flow<TaskWithSubject?>

    @Query("$SELECT_TASK_WITH_SUBJECT WHERE tasks.subjectId = :subjectId ORDER BY tasks.deadlineAt")
    fun observeBySubject(subjectId: Long): Flow<List<TaskWithSubject>>

    @Query("SELECT * FROM tasks WHERE deadlineAt >= :from AND deadlineAt < :to")
    fun observeBetween(from: Long, to: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Query("$SELECT_TASK_WITH_SUBJECT WHERE tasks.id = :id")
    suspend fun getWithSubject(id: Long): TaskWithSubject?

    @Query("SELECT id FROM tasks")
    suspend fun getAllIds(): List<Long>

    @Query(
        """SELECT tasks.id FROM tasks INNER JOIN subjects ON subjects.id = tasks.subjectId
        WHERE subjects.name = :subjectName COLLATE NOCASE AND tasks.title = :title AND tasks.deadlineAt = :deadlineAt
        LIMIT 1""",
    )
    suspend fun findSame(subjectName: String, title: String, deadlineAt: Long): Long?

    @Query("SELECT * FROM tasks WHERE status != 'DONE' AND reminder != 'NONE'")
    suspend fun getActiveWithReminder(): List<TaskEntity>

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("UPDATE tasks SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: TaskStatus)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}
