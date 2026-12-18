package io.github.prateekthakur272.xenora.presentation.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.UriHandler

/**
 * Opens web URLs inside an in-app Chrome Custom Tab themed to match Xenora, falling back to a
 * standard browser intent if no Custom Tabs provider is installed, and delegates non-web schemes.
 */
internal fun openInCustomTab(
    context: Context,
    rawUri: String,
    toolbarColorArgb: Int,
    isDark: Boolean,
) {
    val trimmed = rawUri.trim()
    if (trimmed.isEmpty()) return
    val uri = runCatching {
        val parsed = Uri.parse(trimmed)
        if (parsed.scheme.isNullOrBlank()) Uri.parse("https://$trimmed") else parsed
    }.getOrNull() ?: return

    val scheme = uri.scheme?.lowercase().orEmpty()
    if (scheme == "http" || scheme == "https") {
        val openedCustomTab = runCatching {
            val colors = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(toolbarColorArgb)
                .setNavigationBarColor(toolbarColorArgb)
                .build()
            CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colors)
                .setColorScheme(if (isDark) CustomTabsIntent.COLOR_SCHEME_DARK else CustomTabsIntent.COLOR_SCHEME_LIGHT)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .build()
                .launchUrl(context, uri)
            true
        }.getOrDefault(false)
        if (openedCustomTab) return
    }

    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }.onFailure {
        Toast.makeText(context, "Couldn't open link", Toast.LENGTH_SHORT).show()
    }
}

/** Compose [UriHandler] backed by Chrome Custom Tabs so every link in the app opens in-app. */
@Composable
internal fun rememberCustomTabUriHandler(): UriHandler {
    val context = LocalContext.current
    val toolbarColor = greyPageCardColor().toArgb()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(context, toolbarColor, isDark) {
        object : UriHandler {
            override fun openUri(uri: String) {
                openInCustomTab(context, uri, toolbarColor, isDark)
            }
        }
    }
}
