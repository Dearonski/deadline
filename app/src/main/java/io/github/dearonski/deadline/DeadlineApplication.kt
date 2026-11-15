package io.github.dearonski.deadline

import android.app.Application
import io.github.dearonski.deadline.data.DeadlineDatabase
import io.github.dearonski.deadline.data.TaskRepository

class DeadlineApplication : Application() {
    val repository: TaskRepository by lazy { TaskRepository(DeadlineDatabase.create(this)) }
}
