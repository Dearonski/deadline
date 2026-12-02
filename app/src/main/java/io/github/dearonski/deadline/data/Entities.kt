package io.github.dearonski.deadline.data

import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

enum class TaskStatus { NOT_STARTED, IN_PROGRESS, DONE }

enum class ReminderOffset(val minutes: Long) {
    NONE(0),
    HOUR_1(60),
    HOURS_3(180),
    DAY_1(24 * 60),
}

fun reminderAt(deadlineAt: Long, reminder: ReminderOffset): Long? =
    if (reminder == ReminderOffset.NONE) null else deadlineAt - reminder.minutes * 60_000

@Entity(
    tableName = "subjects",
    indices = [Index(value = ["name"], unique = true)],
)
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subjectId"), Index("deadlineAt")],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val deadlineAt: Long,
    val status: TaskStatus = TaskStatus.NOT_STARTED,
    val reminder: ReminderOffset = ReminderOffset.NONE,
    val note: String = "",
)

data class TaskWithSubject(
    @Embedded val task: TaskEntity,
    val subjectName: String,
)

data class SubjectWithActiveCount(
    val id: Long,
    val name: String,
    val activeCount: Int,
)
