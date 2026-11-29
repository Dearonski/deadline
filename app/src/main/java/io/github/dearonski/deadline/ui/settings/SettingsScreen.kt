package io.github.dearonski.deadline.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dearonski.deadline.BuildConfig
import io.github.dearonski.deadline.DeadlineApplication
import io.github.dearonski.deadline.data.DemoData
import io.github.dearonski.deadline.ui.components.DeadlineCard
import io.github.dearonski.deadline.ui.components.ScreenPadding
import io.github.dearonski.deadline.ui.components.SecondaryButton
import io.github.dearonski.deadline.ui.components.TopBar
import io.github.dearonski.deadline.ui.theme.InkSecondary
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    sections: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(title = "Настройки", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
        ) {
            sections()
            SettingsSectionTitle("О приложении")
            DeadlineCard {
                Text("Дедлайн ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Задания, статусы и напоминания хранятся только на этом телефоне и работают без интернета.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun DemoDataSection(onDone: () -> Unit) {
    val repository = (LocalContext.current.applicationContext as DeadlineApplication).repository
    val scope = rememberCoroutineScope()
    SettingsSectionTitle("Для разработки")
    DeadlineCard {
        Text(
            "Заменяет все данные вымышленными заданиями для скриншотов. Есть только в debug-сборке.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
        )
        Spacer(Modifier.height(12.dp))
        SecondaryButton("Заполнить демо-данными", {
            scope.launch {
                DemoData.fill(repository)
                onDone()
            }
        })
    }
}

@Composable
fun SettingsSectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
    )
}
