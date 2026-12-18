package io.github.prateekthakur272.xenora.presentation.features.settings.screen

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.domain.model.ActiveSession
import io.github.prateekthakur272.xenora.domain.model.BlockedSender
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleKind
import io.github.prateekthakur272.xenora.domain.model.PrivacySettingKey
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.DockedTopBar
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.SettingsSkeleton
import io.github.prateekthakur272.xenora.presentation.common.formatChatTime
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.DialogChoice
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsActionRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsChevron
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsChoiceDialog
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsErrorBanner
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionDivider
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionLabel
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSheetHeader
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsToggleRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.settingsBottomInset
import io.github.prateekthakur272.xenora.presentation.features.settings.state.PrivacyActions
import io.github.prateekthakur272.xenora.presentation.features.settings.state.PrivacyUiState
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.PrivacyViewModel

@Composable
fun PrivacySettingsScreen(
    onBack: () -> Unit,
    showBack: Boolean = true,
    viewModel: PrivacyViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack) {
        PrivacyActions(
            onBack = onBack,
            onEditRule = viewModel::editRule,
            onDismissRule = viewModel::dismissRule,
            onSelectAudience = viewModel::setAudience,
            onToggleReadDate = viewModel::setShowReadDate,
            onOpenSessions = viewModel::openSessions,
            onDismissSessions = viewModel::dismissSessions,
            onTerminateSession = viewModel::terminateSession,
            onTerminateAllOtherSessions = viewModel::terminateAllOtherSessions,
            onOpenBlocked = viewModel::openBlocked,
            onDismissBlocked = viewModel::dismissBlocked,
            onUnblock = viewModel::unblock,
            onOpenAccountTtl = viewModel::openAccountTtl,
            onDismissAccountTtl = viewModel::dismissAccountTtl,
            onSelectAccountTtl = viewModel::setAccountTtl,
            onDismissError = viewModel::dismissError,
        )
    }
    PrivacySettingsContent(ui, actions, showBack = showBack)
}

@Composable
fun PrivacySettingsContent(
    ui: PrivacyUiState,
    actions: PrivacyActions,
    showBack: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val bottomInset = settingsBottomInset(isDetailPane = !showBack)

    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize()) {
            DockedTopBar("Privacy & Security", onBack = actions.onBack.takeIf { showBack })
            if (ui.loading) {
                SettingsSkeleton(modifier = Modifier.weight(1f))
            } else {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 8.dp),
                ) {
                    SettingsSectionLabel("Privacy")
                    PrivacySettingKey.entries.forEach { key ->
                        val summary = ui.rules[key]?.displayLabel() ?: "…"
                        SettingsActionRow(
                            title = key.title,
                            icon = key.icon(),
                            trailingValue = summary,
                            onClick = { actions.onEditRule(key) },
                            trailing = { SettingsChevron() },
                        )
                    }
                    SettingsToggleRow(
                        title = "Show read time",
                        icon = AppIcons.MarkRead,
                        checked = ui.security.showReadDate,
                        onCheckedChange = actions.onToggleReadDate,
                    )

                    SettingsSectionDivider()
                    SettingsSectionLabel("Security")
                    SettingsActionRow(
                        title = "Two-Step Verification",
                        icon = AppIcons.Lock,
                        trailingValue = if (ui.security.hasPassword) "On" else "Off",
                    )
                    val sessionCount = ui.security.sessions.size
                    SettingsActionRow(
                        title = "Active sessions",
                        icon = AppIcons.Phone,
                        trailingValue = if (sessionCount == 0) "None" else "$sessionCount",
                        onClick = actions.onOpenSessions,
                        trailing = { SettingsChevron() },
                    )
                    val blockedCount = ui.security.blockedCount
                    SettingsActionRow(
                        title = "Blocked users",
                        icon = AppIcons.Block,
                        trailingValue = "$blockedCount",
                        onClick = actions.onOpenBlocked,
                        trailing = { SettingsChevron() },
                    )
                    SettingsActionRow(
                        title = "Delete account if away",
                        icon = AppIcons.Clock,
                        trailingValue = formatAccountTtl(ui.security.accountTtlDays),
                        onClick = actions.onOpenAccountTtl,
                        trailing = { SettingsChevron() },
                    )
                    Spacer(Modifier.height(bottomInset + 16.dp))
                }
            }
        }
    }

    ui.error?.let { err ->
        SettingsErrorBanner(err, actions.onDismissError, bottomPaddingDp = bottomInset.value.toInt())
    }

    ui.editingRule?.let { key ->
        val options = (if (key.supportsNobody) PrivacyRuleKind.entries else listOf(PrivacyRuleKind.Everyone, PrivacyRuleKind.Contacts))
            .map { kind ->
                DialogChoice(
                    value = kind,
                    label = kind.label,
                    description = when (kind) {
                        PrivacyRuleKind.Everyone -> "Anyone on Telegram"
                        PrivacyRuleKind.Contacts -> "Only people saved in your contacts"
                        PrivacyRuleKind.Nobody -> "Hidden from everyone"
                    },
                )
            }
        SettingsChoiceDialog(
            title = key.title,
            subtitle = "Choose who this applies to on Telegram",
            icon = key.icon(),
            options = options,
            selected = ui.rules[key]?.audience,
            onSelect = { actions.onSelectAudience(key, it) },
            onDismiss = actions.onDismissRule,
        )
    }

    if (ui.showAccountTtl) {
        val options = listOf(30, 90, 180, 365).map { days ->
            DialogChoice(
                value = days,
                label = formatAccountTtl(days),
                description = if (days == 180) "Telegram default" else null,
            )
        }
        SettingsChoiceDialog(
            title = "Account self-destruction",
            subtitle = "Delete your account and all messages if you don't come online for:",
            icon = AppIcons.Clock,
            options = options,
            selected = ui.security.accountTtlDays,
            onSelect = actions.onSelectAccountTtl,
            onDismiss = actions.onDismissAccountTtl,
        )
    }

    if (ui.showSessions) {
        ActiveSessionsSheet(
            sessions = ui.security.sessions,
            busy = ui.busy,
            onTerminate = actions.onTerminateSession,
            onTerminateAllOther = actions.onTerminateAllOtherSessions,
            onDismiss = actions.onDismissSessions,
        )
    }

    if (ui.showBlocked) {
        BlockedSendersSheet(
            senders = ui.security.blockedSenders,
            busy = ui.busy,
            onUnblock = actions.onUnblock,
            onDismiss = actions.onDismissBlocked,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveSessionsSheet(
    sessions: List<ActiveSession>,
    busy: Boolean,
    onTerminate: (Long) -> Unit,
    onTerminateAllOther: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            SettingsSheetHeader(
                title = "Active sessions",
                subtitle = "${sessions.size} ${if (sessions.size == 1) "device" else "devices"} signed in",
                icon = AppIcons.Phone,
                trailing = {
                    if (sessions.any { !it.isCurrent }) {
                        TextButton(onClick = onTerminateAllOther, enabled = !busy) {
                            Text("End others", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
            )
            LazyColumn {
                itemsIndexed(sessions, key = { _, s -> s.id }) { index, session ->
                    if (index > 0) {
                        HorizontalDivider(Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    SessionRow(session, busy = busy, onTerminate = { onTerminate(session.id) })
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SessionRow(session: ActiveSession, busy: Boolean, onTerminate: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    session.deviceModel.ifBlank { session.platform.ifBlank { "Device" } },
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (session.isCurrent) {
                    Text(
                        "This device",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            val appLine = listOf(session.appName, session.appVersion).filter { it.isNotBlank() }.joinToString(" ")
            val placeLine = listOfNotNull(
                session.location.takeIf { it.isNotBlank() },
                session.lastActiveDate.takeIf { it > 0 }?.let(::formatChatTime),
            ).joinToString(" · ")
            if (appLine.isNotBlank()) {
                Text(appLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            if (placeLine.isNotBlank()) {
                Text(placeLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        if (!session.isCurrent) {
            TextButton(onClick = onTerminate, enabled = !busy) {
                Text("End", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlockedSendersSheet(
    senders: List<BlockedSender>,
    busy: Boolean,
    onUnblock: (BlockedSender) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            SettingsSheetHeader(
                title = "Blocked users",
                subtitle = if (senders.isEmpty()) "Nobody is blocked" else "${senders.size} blocked",
                icon = AppIcons.Block,
            )
            if (senders.isEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("No blocked users", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "People you block won't be able to message or call you.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn {
                    itemsIndexed(senders, key = { _, s -> "${s.isUser}_${s.senderId}" }) { index, sender ->
                        if (index > 0) {
                            HorizontalDivider(Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(sender.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                sender.username?.let {
                                    Text("@$it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            TextButton(onClick = { onUnblock(sender) }, enabled = !busy) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PrivacySettingKey.icon() = when (this) {
    PrivacySettingKey.PhoneNumber -> AppIcons.Phone
    PrivacySettingKey.LastSeen -> AppIcons.Clock
    PrivacySettingKey.ProfilePhotos -> AppIcons.Image
    PrivacySettingKey.Bio -> AppIcons.Info
    PrivacySettingKey.ForwardedMessages -> AppIcons.Forward
    PrivacySettingKey.Calls, PrivacySettingKey.PeerToPeerCalls -> AppIcons.Phone
    PrivacySettingKey.ChatInvites -> AppIcons.Contacts
    PrivacySettingKey.VoiceMessages -> AppIcons.Mic
}

internal fun formatAccountTtl(days: Int): String = when {
    days >= 365 -> "1 year"
    days >= 30 -> {
        val months = days / 30
        if (months == 1) "1 month" else "$months months"
    }
    else -> "$days days"
}
