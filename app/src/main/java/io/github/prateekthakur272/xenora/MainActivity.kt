package io.github.prateekthakur272.xenora

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.prateekthakur272.xenora.data.push.PushNotificationManager
import io.github.prateekthakur272.xenora.domain.model.AuthStep
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.presentation.features.auth.viewmodel.AuthViewModel
import io.github.prateekthakur272.xenora.presentation.navigation.AppThemeViewModel
import io.github.prateekthakur272.xenora.presentation.navigation.XenoraRoot
import io.github.prateekthakur272.xenora.presentation.theme.XenoraTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val themeViewModel: AppThemeViewModel by viewModels()
    private var pendingChatId by mutableLongStateOf(0L)

    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the system splash up until Telegram reports the first real login step, so the app opens
        // straight onto the right screen instead of splash -> spinner -> screen.
        installSplashScreen().setKeepOnScreenCondition { authViewModel.state.value.step is AuthStep.Loading }
        super.onCreate(savedInstanceState)
        pendingChatId = extractChatId(intent)
        setContent {
            val settings by themeViewModel.settings.collectAsStateWithLifecycle()
            val dark = when (settings.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Status and navigation bar icons follow the app's theme, not only the phone's.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                onDispose { }
            }
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            XenoraTheme(darkTheme = dark) {
                XenoraRoot(
                    pendingChatId = pendingChatId.takeIf { it != 0L },
                    onConsumedPendingChat = { pendingChatId = 0L },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val chatId = extractChatId(intent)
        if (chatId != 0L) pendingChatId = chatId
    }

    private fun extractChatId(intent: Intent?): Long =
        intent?.getLongExtra(PushNotificationManager.EXTRA_CHAT_ID, 0L) ?: 0L
}
