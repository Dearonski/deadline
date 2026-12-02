package io.github.dearonski.deadline.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import io.github.dearonski.deadline.data.Reminders
import io.github.dearonski.deadline.data.TaskEntity
import io.github.dearonski.deadline.data.TaskStatus
import io.github.dearonski.deadline.data.reminderAt

class AlarmReminders(private val context: Context) : Reminders {
    private val alarmManager: AlarmManager = requireNotNull(context.getSystemService())

    val canScheduleExact: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun sync(task: TaskEntity) {
        val at = reminderAt(task.deadlineAt, task.reminder)
        if (task.status == TaskStatus.DONE || at == null || at <= System.currentTimeMillis()) {
            cancel(task.id)
            return
        }
        val pending = pendingIntent(task.id, at, PendingIntent.FLAG_UPDATE_CURRENT)!!
        if (canScheduleExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            // Without the exact-alarm grant a plain inexact alarm may slip by hours; a 10-minute window is the tightest allowed.
            alarmManager.setWindow(AlarmManager.RTC_WAKEUP, at, FALLBACK_WINDOW_MS, pending)
        }
    }

    override fun cancel(taskId: Long) {
        pendingIntent(taskId, remindAt = 0, flags = PendingIntent.FLAG_NO_CREATE)?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
        Notifications.cancel(context, taskId)
    }

    private fun pendingIntent(taskId: Long, remindAt: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setData("deadline://reminder/$taskId".toUri())
            .putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId)
            .putExtra(ReminderReceiver.EXTRA_REMIND_AT, remindAt)
        return PendingIntent.getBroadcast(context, 0, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    private companion object {
        const val FALLBACK_WINDOW_MS = 10 * 60_000L
    }
}
