package io.github.dearonski.deadline.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.dearonski.deadline.DeadlineApplication
import io.github.dearonski.deadline.data.TaskStatus
import io.github.dearonski.deadline.data.reminderAt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    receiverScope.launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
        val expectedAt = intent.getLongExtra(EXTRA_REMIND_AT, 0L)
        val repository = (context.applicationContext as DeadlineApplication).repository
        runAsync {
            val item = repository.getTaskWithSubject(taskId) ?: return@runAsync
            val task = item.task
            // Skip alarms left over from an older deadline or reminder choice, or for a task already submitted.
            val stillValid = task.status != TaskStatus.DONE &&
                reminderAt(task.deadlineAt, task.reminder) == expectedAt
            if (stillValid) Notifications.show(context, item)
        }
    }

    companion object {
        const val EXTRA_TASK_ID = "taskId"
        const val EXTRA_REMIND_AT = "remindAt"
    }
}

// Android drops all alarms on reboot and shifts them on clock/time zone changes, so they are rebuilt from the database.
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repository = (context.applicationContext as DeadlineApplication).repository
        runAsync { repository.resyncReminders() }
    }
}
