package io.github.dearonski.deadline

import android.app.Application
import io.github.dearonski.deadline.data.DeadlineDatabase
import io.github.dearonski.deadline.data.TaskRepository
import io.github.dearonski.deadline.reminders.AlarmReminders
import io.github.dearonski.deadline.reminders.Notifications
import io.github.dearonski.deadline.share.LocalNetwork
import io.github.dearonski.deadline.share.ServerSettings
import io.github.dearonski.deadline.share.ShareClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DeadlineApplication : Application() {
    val reminders: AlarmReminders by lazy { AlarmReminders(this) }
    val repository: TaskRepository by lazy { TaskRepository(DeadlineDatabase.create(this), reminders) }
    val serverSettings: ServerSettings by lazy { ServerSettings(this) }
    val shareClient: ShareClient by lazy {
        ShareClient(
            baseUrl = { serverSettings.serverUrl },
            localNetworkBlocked = { url -> LocalNetwork.isBlocked(this, url) },
        )
    }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannel(this)
        // Revoking the exact-alarm grant drops scheduled alarms without any broadcast, so restore them on every start.
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch { repository.resyncReminders() }
    }
}
