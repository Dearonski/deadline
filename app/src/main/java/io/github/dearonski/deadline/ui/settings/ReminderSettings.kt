package io.github.dearonski.deadline.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.dearonski.deadline.DeadlineApplication
import io.github.dearonski.deadline.reminders.Notifications
import io.github.dearonski.deadline.ui.components.DeadlineCard
import io.github.dearonski.deadline.ui.components.SecondaryButton
import io.github.dearonski.deadline.ui.theme.Danger
import io.github.dearonski.deadline.ui.theme.InkSecondary
import io.github.dearonski.deadline.ui.theme.Outline

private fun needsNotificationPermission(context: Context) =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifications.canPost(context)

@Composable
fun rememberNotificationPermissionRequest(onResult: (Boolean) -> Unit): () -> Boolean {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    return remember(context, launcher) {
        {
            if (needsNotificationPermission(context)) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                true
            } else {
                false
            }
        }
    }
}

@Composable
fun RemindersSection() {
    val context = LocalContext.current
    val reminders = (context.applicationContext as DeadlineApplication).reminders
    var notificationsOn by remember { mutableStateOf(Notifications.canPost(context)) }
    var exactOn by remember { mutableStateOf(reminders.canScheduleExact) }
    LifecycleResumeEffect(Unit) {
        notificationsOn = Notifications.canPost(context)
        exactOn = reminders.canScheduleExact
        onPauseOrDispose { }
    }
    val requestPermission = rememberNotificationPermissionRequest { granted ->
        notificationsOn = granted
        if (!granted) context.openNotificationSettings()
    }

    SettingsSectionTitle("Напоминания")
    DeadlineCard {
        StatusBlock(
            title = "Уведомления",
            status = if (notificationsOn) "Разрешены" else "Выключены — напоминания не придут",
            ok = notificationsOn,
            actionLabel = "Разрешить уведомления".takeUnless { notificationsOn },
            onAction = { if (!requestPermission()) context.openNotificationSettings() },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Outline)
            StatusBlock(
                title = "Точное время",
                status = if (exactOn) "Напоминание приходит минута в минуту" else "Напоминание может опоздать до 10 минут",
                ok = exactOn,
                actionLabel = "Разрешить точное время".takeUnless { exactOn },
                onAction = {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()),
                    )
                },
            )
        }
    }
}

@Composable
private fun StatusBlock(
    title: String,
    status: String,
    ok: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Column {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(2.dp))
        Text(status, style = MaterialTheme.typography.bodyMedium, color = if (ok) InkSecondary else Danger)
        if (actionLabel != null) {
            Spacer(Modifier.height(12.dp))
            SecondaryButton(actionLabel, onAction)
        }
    }
}

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}
