package io.github.dearonski.deadline.data

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver

@Database(
    entities = [SubjectEntity::class, TaskEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class DeadlineDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun taskDao(): TaskDao

    companion object {
        fun create(context: Context): DeadlineDatabase =
            Room.databaseBuilder<DeadlineDatabase>(context, "deadline.db")
                .setDriver(AndroidSQLiteDriver())
                .build()
    }
}
