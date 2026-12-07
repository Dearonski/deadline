package io.github.dearonski.deadline.share

import android.content.Context
import android.security.NetworkSecurityPolicy
import androidx.core.content.edit
import io.github.dearonski.deadline.BuildConfig
import java.net.URI

class ServerSettings(context: Context) {
    private val prefs = context.getSharedPreferences("share_server", Context.MODE_PRIVATE)

    var serverUrl: String
        get() = prefs.getString(KEY_URL, null) ?: BuildConfig.DEFAULT_SHARE_SERVER_URL
        set(value) = prefs.edit { putString(KEY_URL, value.trim().trimEnd('/')) }

    companion object {
        private const val KEY_URL = "url"

        fun validate(raw: String): String? {
            val value = raw.trim()
            if (value.isEmpty()) return "Введите адрес сервера"
            val uri = runCatching { URI(value) }.getOrNull()
            val scheme = uri?.scheme?.lowercase()
            if (uri == null || scheme !in setOf("http", "https") || uri.host.isNullOrBlank()) {
                return "Адрес должен начинаться с http:// или https://"
            }
            if (scheme == "http" && !NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(uri.host)) {
                return "Эта сборка подключается только по https://"
            }
            return null
        }
    }
}
