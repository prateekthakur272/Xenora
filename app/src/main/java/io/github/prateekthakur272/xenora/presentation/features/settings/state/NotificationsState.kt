package io.github.prateekthakur272.xenora.presentation.features.settings.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.AppSettings
import io.github.prateekthakur272.xenora.domain.model.ChatScopeNotificationSettings
import io.github.prateekthakur272.xenora.domain.model.NotificationScope
import io.github.prateekthakur272.xenora.domain.model.NotificationSoundItem

data class NotificationsUiState(
    val scopes: Map<NotificationScope, ChatScopeNotificationSettings> = emptyMap(),
    val sounds: List<NotificationSoundItem> = emptyList(),
    val appSettings: AppSettings = AppSettings(),
    val editingScope: NotificationScope? = null,
    val confirmReset: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null,
)

@Stable
class NotificationsActions(
    val onBack: () -> Unit = {},
    val onToggleScope: (NotificationScope, Boolean) -> Unit = { _, _ -> },
    val onEditScope: (NotificationScope) -> Unit = {},
    val onDismissScope: () -> Unit = {},
    val onSetShowPreview: (NotificationScope, Boolean) -> Unit = { _, _ -> },
    val onSetSound: (NotificationScope, Long) -> Unit = { _, _ -> },
    val onSetDisablePinned: (NotificationScope, Boolean) -> Unit = { _, _ -> },
    val onSetDisableMentions: (NotificationScope, Boolean) -> Unit = { _, _ -> },
    val onSetCallNotifications: (Boolean) -> Unit = {},
    val onSetCallRingtone: (Boolean) -> Unit = {},
    val onSetCallVibrate: (Boolean) -> Unit = {},
    val onSetInAppSounds: (Boolean) -> Unit = {},
    val onSetInAppVibrate: (Boolean) -> Unit = {},
    val onSetInAppPreview: (Boolean) -> Unit = {},
    val onAskReset: () -> Unit = {},
    val onDismissReset: () -> Unit = {},
    val onConfirmReset: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)
