package io.github.dearonski.deadline.share

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dearonski.deadline.ui.appViewModelOf
import io.github.dearonski.deadline.ui.components.DeadlineCard
import io.github.dearonski.deadline.ui.components.FieldError
import io.github.dearonski.deadline.ui.components.InputField
import io.github.dearonski.deadline.ui.components.SecondaryButton
import io.github.dearonski.deadline.ui.settings.SettingsSectionTitle
import io.github.dearonski.deadline.ui.theme.InkSecondary
import io.github.dearonski.deadline.ui.theme.Success
import kotlinx.coroutines.launch

class ServerSettingsViewModel(
    private val settings: ServerSettings,
    private val client: ShareClient,
) : ViewModel() {
    var url by mutableStateOf(settings.serverUrl)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var status by mutableStateOf<String?>(null)
        private set
    var checking by mutableStateOf(false)
        private set

    fun onUrlChange(value: String) {
        url = value
        error = null
        status = null
    }

    fun save(): Boolean {
        if (checking) return false
        error = ServerSettings.validate(url)
        if (error != null) return false
        settings.serverUrl = url
        url = settings.serverUrl
        return true
    }

    fun check() {
        checking = true
        viewModelScope.launch {
            when (val result = client.checkHealth()) {
                is ShareResult.Success -> status = "Сервер доступен"
                is ShareResult.Failure -> error = result.error.message
            }
            checking = false
        }
    }
}

@Composable
fun ServerSection() {
    val viewModel = appViewModelOf { ServerSettingsViewModel(it.serverSettings, it.shareClient) }
    val withLocalNetwork = rememberLocalNetworkAccess()
    SettingsSectionTitle("Обмен заданиями")
    DeadlineCard {
        Text(
            "Через этот сервер задания передаются по коду. Остальное приложение работает без него.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
        )
        Spacer(Modifier.height(12.dp))
        InputField(
            value = viewModel.url,
            onValueChange = viewModel::onUrlChange,
            placeholder = "https://deadline.example.ru",
            isError = viewModel.error != null,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
        )
        FieldError(viewModel.error)
        viewModel.status?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Success)
        }
        Spacer(Modifier.height(12.dp))
        SecondaryButton(if (viewModel.checking) "Проверяем…" else "Сохранить и проверить", {
            if (viewModel.save()) withLocalNetwork { viewModel.check() }
        })
    }
}
