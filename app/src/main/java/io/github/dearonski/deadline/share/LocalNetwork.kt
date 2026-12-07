package io.github.dearonski.deadline.share

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import io.github.dearonski.deadline.DeadlineApplication
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI

object LocalNetwork {
    const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
    private const val ENFORCED_SINCE_SDK = 37
    private val LOCAL_SUFFIXES = listOf(".local", ".lan", ".home.arpa")

    fun isLocal(url: String): Boolean {
        val host = runCatching { URI(url.trim()).host }.getOrNull()?.trim('[', ']')?.lowercase() ?: return false
        if (host == "localhost" || LOCAL_SUFFIXES.any(host::endsWith)) return true
        val isIpLiteral = host.all { it.isDigit() || it == '.' } || ':' in host
        if (!isIpLiteral) return false
        val address = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return false
        val uniqueLocalV6 = address is Inet6Address && (address.address[0].toInt() and 0xFE) == 0xFC
        return address.isSiteLocalAddress || address.isLinkLocalAddress || address.isLoopbackAddress || uniqueLocalV6
    }

    fun isBlocked(context: Context, url: String): Boolean =
        Build.VERSION.SDK_INT >= ENFORCED_SINCE_SDK && isLocal(url) &&
            ContextCompat.checkSelfPermission(context, PERMISSION) != PackageManager.PERMISSION_GRANTED
}

@Composable
fun rememberLocalNetworkAccess(): (() -> Unit) -> Unit {
    val context = LocalContext.current
    val settings = (context.applicationContext as DeadlineApplication).serverSettings
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.invoke()
        pending = null
    }
    return remember(context, launcher) {
        { action ->
            if (LocalNetwork.isBlocked(context, settings.serverUrl)) {
                pending = action
                launcher.launch(LocalNetwork.PERMISSION)
            } else {
                action()
            }
        }
    }
}
