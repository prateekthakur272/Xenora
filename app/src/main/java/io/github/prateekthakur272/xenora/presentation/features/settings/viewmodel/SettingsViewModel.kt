package io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.domain.usecase.ManageAppSettings
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsSearchItem
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsSearchTarget
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val app: ManageAppSettings,
) : ViewModel() {
    private val query = MutableStateFlow("")

    val state: StateFlow<SettingsUiState> = combine(app.settings, query) { settings, q ->
        SettingsUiState(
            settings = settings,
            query = q,
            searchResults = searchSettings(q),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState(app.settings.value))

    fun setThemeMode(mode: ThemeMode) = app.setThemeMode(mode)
    fun setQuery(value: String) {
        query.value = value
    }
}

internal val SETTINGS_SEARCH_INDEX = listOf(
    SettingsSearchItem("Edit profile & personal details", "Account", SettingsSearchTarget.Account, listOf("name", "bio", "username", "photo", "avatar", "phone", "log out")),
    SettingsSearchItem("Theme", "Appearance", SettingsSearchTarget.Appearance, listOf("dark", "light", "system", "appearance", "colors")),
    SettingsSearchItem("Phone number, last seen & online", "Privacy & Security", SettingsSearchTarget.Privacy, listOf("privacy", "profile photo", "bio", "forwarded", "invites", "voice")),
    SettingsSearchItem("Calls & peer-to-peer", "Privacy & Security", SettingsSearchTarget.Privacy, listOf("calls", "p2p", "privacy")),
    SettingsSearchItem("Read receipts", "Privacy & Security", SettingsSearchTarget.Privacy, listOf("read time", "ticks", "seen", "privacy")),
    SettingsSearchItem("Two-Step Verification & active sessions", "Privacy & Security", SettingsSearchTarget.Privacy, listOf("password", "security", "devices", "sessions", "blocked", "delete account")),
    SettingsSearchItem("Private chats, groups & channels", "Notifications", SettingsSearchTarget.Notifications, listOf("mute", "preview", "mentions", "pinned", "alerts")),
    SettingsSearchItem("Notification sounds", "Notifications", SettingsSearchTarget.Notifications, listOf("sound", "ringtone", "vibrate", "in-app", "calls", "reset")),
    SettingsSearchItem("Open source licenses", "About", SettingsSearchTarget.Licenses, listOf("licenses", "third-party", "legal", "libraries", "tdlib")),
)

internal fun searchSettings(query: String): List<SettingsSearchItem> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return SETTINGS_SEARCH_INDEX.filter { item ->
        item.title.contains(q, ignoreCase = true) ||
            item.sectionLabel.contains(q, ignoreCase = true) ||
            item.keywords.any { it.contains(q, ignoreCase = true) }
    }
}
