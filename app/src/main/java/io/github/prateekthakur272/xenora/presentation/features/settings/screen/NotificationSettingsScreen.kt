package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.domain.model.ChatScopeNotificationSettings
import io.github.prateekthakur272.xenora.domain.model.NotificationScope
import io.github.prateekthakur272.xenora.domain.model.NotificationSoundItem
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.DockedTopBar
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.SettingsSkeleton
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsActionRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsConfirmDialog
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsErrorBanner
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionDivider
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionLabel
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSheetHeader
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSwitch
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsToggleRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.settingsBottomInset
import io.github.prateekthakur272.xenora.presentation.features.settings.state.NotificationsActions
import io.github.prateekthakur272.xenora.presentation.features.settings.state.NotificationsUiState
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.NotificationsViewModel

@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    showBack: Boolean = true,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack) {
        NotificationsActions(
            onBack = onBack,
            onToggleScope = viewModel::setScopeEnabled,
            onEditScope = viewModel::editScope,
            onDismissScope = viewModel::dismissScope,
            onSetShowPreview = viewModel::setShowPreview,
            onSetSound = viewModel::setSound,
            onSetDisablePinned = viewModel::setDisablePinned,
            onSetDisableMentions = viewModel::setDisableMentions,
            onSetCallNotifications = viewModel::setCallNotifications,
            onSetCallRingtone = viewModel::setCallRingtone,
            onSetCallVibrate = viewModel::setCallVibrate,
            onSetInAppSounds = viewModel::setInAppSounds,
            onSetInAppVibrate = viewModel::setInAppVibrate,
            onSetInAppPreview = viewModel::setInAppPreview,
            onAskReset = viewModel::askReset,
            onDismissReset = viewModel::dismissReset,
            onConfirmReset = viewModel::confirmReset,
            onDismissError = viewModel::dismissError,
        )
    }
    NotificationSettingsContent(ui, actions, showBack = showBack)
}

@Composable
fun NotificationSettingsContent(
    ui: NotificationsUiState,
    actions: NotificationsActions,
    showBack: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val bottomInset = settingsBottomInset(isDetailPane = !showBack)

    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize()) {
            DockedTopBar("Notifications", onBack = actions.onBack.takeIf { showBack })
            if (ui.loading) {
                SettingsSkeleton(modifier = Modifier.weight(1f))
            } else {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 8.dp),
                ) {
                    SettingsSectionLabel("Messages")
                    NotificationScope.entries.forEach { scope ->
                        val cfg = ui.scopes[scope] ?: ChatScopeNotificationSettings(scope)
                        SettingsActionRow(
                            title = scope.title,
                            icon = scope.icon(),
                            trailingValue = if (cfg.enabled) soundLabel(cfg.soundId, ui.sounds) else "Off",
                            onClick = { actions.onEditScope(scope) },
                            trailing = {
                                SettingsSwitch(
                                    checked = cfg.enabled,
                                    onCheckedChange = { actions.onToggleScope(scope, it) },
                                )
                            },
                        )
                    }

                    SettingsSectionDivider()
                    SettingsSectionLabel("Calls")
                    SettingsToggleRow(
                        title = "Call notifications",
                        icon = AppIcons.Phone,
                        checked = ui.appSettings.callNotifications,
                        onCheckedChange = actions.onSetCallNotifications,
                    )
                    SettingsToggleRow(
                        title = "Ringtone",
                        icon = AppIcons.Unmute,
                        checked = ui.appSettings.callRingtone,
                        enabled = ui.appSettings.callNotifications,
                        onCheckedChange = actions.onSetCallRingtone,
                    )
                    SettingsToggleRow(
                        title = "Vibrate",
                        icon = AppIcons.Bell,
                        checked = ui.appSettings.callVibrate,
                        enabled = ui.appSettings.callNotifications,
                        onCheckedChange = actions.onSetCallVibrate,
                    )

                    SettingsSectionDivider()
                    SettingsSectionLabel("In-app")
                    SettingsToggleRow(
                        title = "In-app sounds",
                        icon = AppIcons.Unmute,
                        checked = ui.appSettings.inAppSounds,
                        onCheckedChange = actions.onSetInAppSounds,
                    )
                    SettingsToggleRow(
                        title = "In-app vibrate",
                        icon = AppIcons.Bell,
                        checked = ui.appSettings.inAppVibrate,
                        onCheckedChange = actions.onSetInAppVibrate,
                    )
                    SettingsToggleRow(
                        title = "In-app preview",
                        icon = AppIcons.Message,
                        checked = ui.appSettings.inAppPreview,
                        onCheckedChange = actions.onSetInAppPreview,
                    )

                    SettingsSectionDivider()
                    SettingsActionRow(
                        title = "Reset all notifications",
                        icon = AppIcons.Delete,
                        iconTint = MaterialTheme.colorScheme.error,
                        titleColor = MaterialTheme.colorScheme.error,
                        onClick = actions.onAskReset,
                    )
                    Spacer(Modifier.height(bottomInset + 16.dp))
                }
            }
        }
    }

    ui.error?.let { err ->
        SettingsErrorBanner(err, actions.onDismissError, bottomPaddingDp = bottomInset.value.toInt())
    }

    ui.editingScope?.let { scope ->
        val cfg = ui.scopes[scope] ?: ChatScopeNotificationSettings(scope)
        ScopeNotificationSheet(
            scope = scope,
            settings = cfg,
            sounds = ui.sounds,
            onToggleEnabled = { actions.onToggleScope(scope, it) },
            onTogglePreview = { actions.onSetShowPreview(scope, it) },
            onSelectSound = { actions.onSetSound(scope, it) },
            onTogglePinned = { actions.onSetDisablePinned(scope, !it) },
            onToggleMentions = { actions.onSetDisableMentions(scope, !it) },
            onDismiss = actions.onDismissScope,
        )
    }

    if (ui.confirmReset) {
        SettingsConfirmDialog(
            title = "Reset all notifications?",
            message = "This resets custom chat, group, channel, and sound settings back to defaults.",
            confirmLabel = "Reset",
            icon = AppIcons.Delete,
            onConfirm = actions.onConfirmReset,
            onDismiss = actions.onDismissReset,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScopeNotificationSheet(
    scope: NotificationScope,
    settings: ChatScopeNotificationSettings,
    sounds: List<NotificationSoundItem>,
    onToggleEnabled: (Boolean) -> Unit,
    onTogglePreview: (Boolean) -> Unit,
    onSelectSound: (Long) -> Unit,
    onTogglePinned: (Boolean) -> Unit,
    onToggleMentions: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()),
        ) {
            SettingsSheetHeader(
                title = scope.title,
                subtitle = if (settings.enabled) "Active" else "Muted",
                icon = scope.icon(),
                trailing = { TextButton(onClick = onDismiss) { Text("Done") } },
            )

            Column(Modifier.padding(top = 4.dp)) {
                SheetSwitchRow(
                    title = "Notifications",
                    subtitle = "Receive alerts for ${scope.title.lowercase()}",
                    checked = settings.enabled,
                    onCheckedChange = onToggleEnabled,
                )
                SheetSwitchRow(
                    title = "Message preview",
                    subtitle = "Show message text inside notifications",
                    checked = settings.showPreview,
                    enabled = settings.enabled,
                    onCheckedChange = onTogglePreview,
                )
                if (scope == NotificationScope.GroupChats) {
                    SheetSwitchRow(
                        title = "Mentions & replies",
                        subtitle = "Notify when someone mentions or replies to you",
                        checked = !settings.disableMentions,
                        enabled = settings.enabled,
                        onCheckedChange = onToggleMentions,
                    )
                    SheetSwitchRow(
                        title = "Pinned messages",
                        subtitle = "Notify when a message is pinned",
                        checked = !settings.disablePinned,
                        enabled = settings.enabled,
                        onCheckedChange = onTogglePinned,
                    )
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            SettingsSectionLabel("Sound")

            val soundOptions = buildList {
                add(ChatScopeNotificationSettings.DEFAULT_SOUND_ID to "Default")
                add(ChatScopeNotificationSettings.SOUND_OFF_ID to "No sound")
                sounds.forEach { add(it.id to it.title) }
            }
            soundOptions.forEach { (id, label) ->
                val selected = settings.soundId == id
                Row(
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 1.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(enabled = settings.enabled) { onSelectSound(id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = null,
                        enabled = settings.enabled,
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                        color = if (settings.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SheetSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SettingsSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun NotificationScope.icon() = when (this) {
    NotificationScope.PrivateChats -> AppIcons.Chats
    NotificationScope.GroupChats -> AppIcons.Contacts
    NotificationScope.ChannelChats -> AppIcons.Bell
}

internal fun scopeSummary(settings: ChatScopeNotificationSettings, sounds: List<NotificationSoundItem>): String {
    if (!settings.enabled) return "Muted"
    val preview = if (settings.showPreview) "Previews on" else "Previews off"
    val sound = soundLabel(settings.soundId, sounds)
    return "On · $preview · $sound"
}

internal fun soundLabel(soundId: Long, sounds: List<NotificationSoundItem>): String = when (soundId) {
    ChatScopeNotificationSettings.SOUND_OFF_ID -> "No sound"
    ChatScopeNotificationSettings.DEFAULT_SOUND_ID -> "Default sound"
    else -> sounds.firstOrNull { it.id == soundId }?.title ?: "Custom sound"
}
