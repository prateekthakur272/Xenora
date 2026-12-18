package io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.NotificationScope
import io.github.prateekthakur272.xenora.domain.model.NotificationSoundItem
import io.github.prateekthakur272.xenora.domain.repository.NotificationSettingsRepository
import io.github.prateekthakur272.xenora.domain.usecase.ManageAppSettings
import io.github.prateekthakur272.xenora.presentation.features.settings.state.NotificationsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repo: NotificationSettingsRepository,
    private val app: ManageAppSettings,
) : ViewModel() {
    private data class Local(
        val sounds: List<NotificationSoundItem> = emptyList(),
        val editingScope: NotificationScope? = null,
        val confirmReset: Boolean = false,
        val loaded: Boolean = false,
        val error: String? = null,
    )

    private val local = MutableStateFlow(Local())

    val state: StateFlow<NotificationsUiState> = combine(
        repo.observeScopeSettings(),
        app.settings,
        local,
    ) { scopes, appSettings, l ->
        NotificationsUiState(
            scopes = scopes,
            sounds = l.sounds,
            appSettings = appSettings,
            editingScope = l.editingScope,
            confirmReset = l.confirmReset,
            loading = !l.loaded,
            error = l.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState())

    init {
        viewModelScope.launch {
            runCatching { repo.refreshScopes() }
            val sounds = runCatching { repo.savedSounds() }.getOrDefault(emptyList())
            local.update { it.copy(sounds = sounds, loaded = true) }
        }
    }

    fun editScope(scope: NotificationScope) = local.update { it.copy(editingScope = scope) }
    fun dismissScope() = local.update { it.copy(editingScope = null) }
    fun askReset() = local.update { it.copy(confirmReset = true) }
    fun dismissReset() = local.update { it.copy(confirmReset = false) }
    fun dismissError() = local.update { it.copy(error = null) }

    fun setScopeEnabled(scope: NotificationScope, enabled: Boolean) = runMutation {
        repo.setScopeEnabled(scope, enabled)
    }

    fun setShowPreview(scope: NotificationScope, showPreview: Boolean) = runMutation {
        repo.setShowPreview(scope, showPreview)
    }

    fun setSound(scope: NotificationScope, soundId: Long) = runMutation {
        repo.setSound(scope, soundId)
    }

    fun setDisablePinned(scope: NotificationScope, disablePinned: Boolean) = runMutation {
        repo.setDisablePinned(scope, disablePinned)
    }

    fun setDisableMentions(scope: NotificationScope, disableMentions: Boolean) = runMutation {
        repo.setDisableMentions(scope, disableMentions)
    }

    fun setCallNotifications(enabled: Boolean) = app.setCallNotifications(enabled)
    fun setCallRingtone(enabled: Boolean) = app.setCallRingtone(enabled)
    fun setCallVibrate(enabled: Boolean) = app.setCallVibrate(enabled)
    fun setInAppSounds(enabled: Boolean) = app.setInAppSounds(enabled)
    fun setInAppVibrate(enabled: Boolean) = app.setInAppVibrate(enabled)
    fun setInAppPreview(enabled: Boolean) = app.setInAppPreview(enabled)

    fun confirmReset() {
        local.update { it.copy(confirmReset = false) }
        runMutation {
            repo.resetAllNotifications()
            app.resetNotificationPreferences()
        }
    }

    private fun runMutation(block: suspend () -> Unit) {
        viewModelScope.launch {
            local.update { it.copy(error = null) }
            try {
                block()
            } catch (e: AppException) {
                local.update { it.copy(error = e.message ?: "Couldn't update notifications") }
            }
        }
    }
}
