package io.github.prateekthakur272.xenora.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.usecase.DownloadFile
import io.github.prateekthakur272.xenora.domain.usecase.ObserveFile
import io.github.prateekthakur272.xenora.domain.usecase.ObservePremium
import io.github.prateekthakur272.xenora.domain.usecase.PauseFileDownload
import io.github.prateekthakur272.xenora.domain.usecase.StreamFile
import io.github.prateekthakur272.xenora.presentation.media.FileAccess
import io.github.prateekthakur272.xenora.presentation.media.LocalFileAccess
import io.github.prateekthakur272.xenora.presentation.premium.LocalIsPremium
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    observePremium: ObservePremium,
    observeFile: ObserveFile,
    downloadFile: DownloadFile,
    pauseFileDownload: PauseFileDownload,
    streamFile: StreamFile,
) : ViewModel() {
    val files = FileAccess(observeFile, downloadFile, pauseFileDownload, streamFile)
    val isPremium: StateFlow<Boolean> = observePremium().stateIn(viewModelScope, SharingStarted.Eagerly, false)
}

/** Exposes the app's theme settings to the activity, which needs them before anything is drawn. */
@HiltViewModel
class AppThemeViewModel @Inject constructor(app: io.github.prateekthakur272.xenora.domain.usecase.ManageAppSettings) : ViewModel() {
    val settings: StateFlow<io.github.prateekthakur272.xenora.domain.model.AppSettings> = app.settings
}

/** App root: provides app-wide values (premium status, file access), then hands over to [XenoraNavHost]. */
@Composable
fun XenoraRoot(
    pendingChatId: Long? = null,
    onConsumedPendingChat: () -> Unit = {},
    viewModel: RootViewModel = hiltViewModel(),
) {
    val premium by viewModel.isPremium.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalIsPremium provides premium, LocalFileAccess provides viewModel.files) {
        XenoraNavHost(pendingChatId = pendingChatId, onConsumedPendingChat = onConsumedPendingChat)
    }
}
