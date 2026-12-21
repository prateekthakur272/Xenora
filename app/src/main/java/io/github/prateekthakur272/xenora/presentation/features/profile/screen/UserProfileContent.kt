package io.github.prateekthakur272.xenora.presentation.features.profile.screen

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.SecretChatStage
import io.github.prateekthakur272.xenora.domain.model.UserStatus
import io.github.prateekthakur272.xenora.domain.model.formatAutoDeleteDuration
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenu
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenuItem
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenuSection
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.ProfileSkeleton
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.AutoDeleteTimerDialog
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.CloseSecretChatDialog
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.SecretChatKeyDialog
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.SecretKeyGridPreview
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileActionButton
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileFrame
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileConfirmDialog
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileHeader
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileInfo
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileInfoCard
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ReportDialog
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.SharedMediaSection
import io.github.prateekthakur272.xenora.presentation.features.profile.state.ProfileConfirm
import io.github.prateekthakur272.xenora.presentation.features.profile.state.UserProfileActions
import io.github.prateekthakur272.xenora.presentation.features.profile.state.UserProfileUiState
import io.github.prateekthakur272.xenora.presentation.features.profile.util.lastSeenText
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsActionRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsChevron
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsErrorBanner
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionDivider
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionLabel
import io.github.prateekthakur272.xenora.presentation.media.FullScreenImageViewer
import io.github.prateekthakur272.xenora.presentation.media.FullScreenMediaViewer
import io.github.prateekthakur272.xenora.presentation.media.FullScreenPdfViewer
import io.github.prateekthakur272.xenora.presentation.media.ImageViewerItem
import io.github.prateekthakur272.xenora.presentation.media.MediaViewerItem

/**
 * Minimalist Instagram-style profile for another user; when opened from a Secret Chat,
 * also displays its Encryption Key verification & Self-Destruct Timer controls.
 */
@Composable
fun UserProfileContent(ui: UserProfileUiState, actions: UserProfileActions, modifier: Modifier = Modifier) {
    val profile = ui.profile
    val secret = ui.secretChat
    var menu by remember { mutableStateOf(false) }
    var viewingAvatar by remember { mutableStateOf(false) }
    var viewerMedia by remember { mutableStateOf<Pair<List<MediaViewerItem>, Int>?>(null) }
    var viewerPdf by remember { mutableStateOf<Message?>(null) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val canStartSecret = profile != null && !profile.isSelf && !profile.isBot && secret == null
    val copyable = listOfNotNull(
        profile?.username?.let { "Copy username" to "@$it" },
        profile?.phone?.let { "Copy number" to it },
    )

    val canAct = profile != null && !profile.isSelf
    val shareText = profile?.let { p ->
        listOfNotNull(p.fullName, p.phone, p.username?.let { "@$it" }).joinToString("\n")
    }.takeIf { profile?.phone != null || profile?.username != null }

    LaunchedEffect(ui.notice) {
        ui.notice?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            actions.onDismissNotice()
        }
    }

    ProfileFrame(
        title = if (secret != null) "Secret chat info" else profile?.username?.let { "@$it" } ?: "Profile",
        modifier = modifier,
        onBack = actions.onBack,
        actions = {
            if (copyable.isNotEmpty() || canStartSecret || canAct) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(AppIcons.More, "More") }
                    AppPopupMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (shareText != null || canStartSecret || copyable.isNotEmpty()) {
                            AppPopupMenuSection {
                            if (shareText != null) {
                                AppPopupMenuItem(
                                    text = "Share contact",
                                    icon = AppIcons.Share,
                                    onClick = {
                                        menu = false
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(send, "Share contact"))
                                    },
                                )
                            }
                            if (canStartSecret) {
                                AppPopupMenuItem(
                                    text = "Start secret chat",
                                    icon = AppIcons.Lock,
                                    onClick = { menu = false; actions.onStartSecretChat() },
                                )
                            }
                            copyable.forEach { (label, value) ->
                                AppPopupMenuItem(
                                    text = label,
                                    icon = AppIcons.Copy,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(value))
                                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                        menu = false
                                    },
                                )
                            }
                            }
                        }
                        if (canAct && profile != null) {
                            AppPopupMenuSection {
                                if (profile.isContact) {
                                    AppPopupMenuItem(
                                        text = "Delete contact",
                                        icon = AppIcons.RemoveContact,
                                        destructive = true,
                                        onClick = { menu = false; actions.onAskConfirm(ProfileConfirm.DeleteContact) },
                                    )
                                }
                                AppPopupMenuItem(
                                    text = "Delete chat",
                                    icon = AppIcons.Delete,
                                    destructive = true,
                                    onClick = { menu = false; actions.onAskConfirm(ProfileConfirm.DeleteChat) },
                                )
                                AppPopupMenuItem(
                                    text = if (ui.blocked) "Unblock" else "Block",
                                    icon = AppIcons.Block,
                                    destructive = !ui.blocked,
                                    onClick = {
                                        menu = false
                                        actions.onAskConfirm(if (ui.blocked) ProfileConfirm.Unblock else ProfileConfirm.Block)
                                    },
                                )
                                AppPopupMenuItem(
                                    text = "Report",
                                    icon = AppIcons.Flag,
                                    destructive = true,
                                    onClick = { menu = false; actions.onStartReport() },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) {
        when {
            profile == null && ui.loading -> ProfileSkeleton()
            profile == null -> Box(Modifier.fillMaxWidth().padding(top = 96.dp)) {
                EmptyState(Illustration.Error, "Couldn't load this profile", subtitle = "Check your connection and try again.")
            }
            else -> {
                ProfileHeader(
                    avatarFileId = profile.avatarFileId,
                    name = profile.fullName,
                    subtitle = if (profile.isBot) "bot" else lastSeenText(profile.status),
                    subtitleHighlight = profile.status == UserStatus.Online && !profile.isBot,
                    verified = profile.isVerified,
                    premium = profile.isPremium,
                    bot = profile.isBot,
                    bio = profile.bio,
                    showEditBadge = false,
                    onAvatarClick = profile.avatarFileId?.let { { viewingAvatar = true } },
                )

                if (!profile.isSelf) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileActionButton(
                            label = "Message",
                            icon = AppIcons.Message,
                            primary = true,
                            onClick = actions.onMessage,
                            modifier = Modifier.weight(1f),
                        )
                        if (canStartSecret) {
                            ProfileActionButton(
                                label = "Secret",
                                icon = AppIcons.Lock,
                                onClick = actions.onStartSecretChat,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (!profile.isBot) {
                            ProfileActionButton(
                                label = if (ui.muted) "Unmute" else "Mute",
                                icon = if (ui.muted) AppIcons.Bell else AppIcons.BellOff,
                                onClick = actions.onToggleMute,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (secret != null) {
                    val ready = secret.stage == SecretChatStage.Ready
                    val indices = secret.keyColorIndices()
                    SettingsSectionDivider()
                    SettingsSectionLabel("Secret chat")
                    SettingsActionRow(
                        title = "Encryption key",
                        subtitle = when (secret.stage) {
                            SecretChatStage.Pending -> "Waiting for key exchange…"
                            SecretChatStage.Closed -> "Secret chat closed"
                            SecretChatStage.Ready -> when {
                                ui.isSecretKeyChanged -> "Key changed · Tap to re-verify"
                                ui.isSecretKeyVerified -> "Verified on this device"
                                else -> "End-to-end encrypted · Tap to verify"
                            }
                        },
                        icon = if (ui.isSecretKeyVerified && !ui.isSecretKeyChanged) AppIcons.CheckCircle else AppIcons.Lock,
                        iconTint = when {
                            ui.isSecretKeyChanged -> MaterialTheme.colorScheme.error
                            ui.isSecretKeyVerified -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        onClick = if (ready) actions.onShowEncryptionKey else null,
                        trailing = if (ready) {
                            {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (indices.size >= 144) {
                                        SecretKeyGridPreview(
                                            indices = indices,
                                            modifier = Modifier.size(26.dp),
                                            shape = RoundedCornerShape(6.dp),
                                        )
                                    }
                                    SettingsChevron()
                                }
                            }
                        } else null,
                    )
                    SettingsActionRow(
                        title = "Self-destruct timer",
                        subtitle = "Auto-delete messages after reading",
                        icon = AppIcons.Clock,
                        trailingValue = formatAutoDeleteDuration(secret.autoDeleteSeconds),
                        onClick = if (ready) actions.onOpenAutoDelete else null,
                        trailing = if (ready) ({ SettingsChevron() }) else null,
                    )
                    if (secret.stage != SecretChatStage.Closed) {
                        SettingsActionRow(
                            title = "Close secret chat",
                            subtitle = "Deletes encryption keys on this device",
                            icon = AppIcons.Delete,
                            iconTint = MaterialTheme.colorScheme.error,
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = actions.onAskCloseSecret,
                        )
                    }
                }

                val details = buildList {
                    profile.phone?.let { add(ProfileInfo(it, "Mobile", AppIcons.Phone)) }
                    profile.username?.let { add(ProfileInfo("@$it", "Username", AppIcons.Link)) }
                    profile.bio?.let { add(ProfileInfo(it, "Bio", AppIcons.Info, copyable = false)) }
                    if (profile.commonGroups > 0) {
                        add(
                            ProfileInfo(
                                "${profile.commonGroups} group${if (profile.commonGroups == 1) "" else "s"} in common",
                                "Shared groups",
                                AppIcons.Contacts,
                                copyable = false,
                            ),
                        )
                    }
                }
                if (details.isNotEmpty()) {
                    SettingsSectionDivider()
                    ProfileInfoCard(details)
                }

                if (secret == null) {
                    SettingsSectionDivider()
                    SharedMediaSection(
                        selectedTab = ui.selectedMediaTab,
                        items = ui.sharedMedia[ui.selectedMediaTab].orEmpty(),
                        loading = ui.selectedMediaTab in ui.sharedMediaLoading,
                        hasMore = ui.selectedMediaTab in ui.sharedMediaHasMore,
                        onSelectTab = actions.onSelectMediaTab,
                        onLoadMore = actions.onLoadMoreMedia,
                        onOpenMediaGallery = { gallery, startIdx -> viewerMedia = gallery to startIdx },
                        onOpenPdf = { msg -> viewerPdf = msg },
                        chatTitle = profile.fullName,
                    )
                }

                Spacer(Modifier.navigationBarsPadding().height(16.dp))
            }
        }
    }

    if (ui.showEncryptionKey && secret != null && profile != null) {
        SecretChatKeyDialog(
            chatTitle = profile.fullName,
            details = secret,
            isVerified = ui.isSecretKeyVerified,
            isKeyChanged = ui.isSecretKeyChanged,
            onCopyFingerprint = { fp ->
                clipboard.setText(AnnotatedString(fp))
                Toast.makeText(context, "Fingerprint copied", Toast.LENGTH_SHORT).show()
            },
            onVerify = actions.onVerifyEncryptionKey,
            onRevokeVerification = actions.onRevokeEncryptionKey,
            onDismiss = actions.onDismissEncryptionKey,
        )
    }

    if (ui.showAutoDeletePicker && secret != null) {
        AutoDeleteTimerDialog(
            selectedSeconds = secret.autoDeleteSeconds,
            onSelect = actions.onSelectAutoDelete,
            onDismiss = actions.onDismissAutoDelete,
        )
    }

    if (ui.confirmCloseSecret && secret != null) {
        CloseSecretChatDialog(
            onConfirm = actions.onConfirmCloseSecret,
            onDismiss = actions.onDismissCloseSecret,
        )
    }

    ProfileConfirmDialog(
        confirm = ui.confirm,
        name = profile?.fullName ?: "this user",
        canDeleteForEveryone = ui.canDeleteForEveryone,
        onConfirmBlock = actions.onConfirmBlock,
        onConfirmDeleteContact = actions.onConfirmDeleteContact,
        onConfirmDeleteChat = actions.onConfirmDeleteChat,
        onDismiss = actions.onDismissConfirm,
    )
    ui.report?.let {
        ReportDialog(it, actions.onChooseReportOption, actions.onSubmitReportText, actions.onDismissReport)
    }

    if (viewingAvatar && profile?.avatarFileId != null) {
        FullScreenImageViewer(
            items = listOf(
                ImageViewerItem(
                    fileId = profile.avatarFileId,
                    title = profile.fullName,
                    subtitle = profile.username?.let { "@$it" },
                ),
            ),
            onDismiss = { viewingAvatar = false },
        )
    }

    viewerMedia?.let { (gallery, startIdx) ->
        FullScreenMediaViewer(
            items = gallery,
            initialIndex = startIdx,
            onDismiss = { viewerMedia = null },
        )
    }

    viewerPdf?.let { msg ->
        val d = msg.content as? MessageContent.Document
        if (d != null) {
            FullScreenPdfViewer(
                fileId = d.fileId,
                fileName = d.fileName,
                title = if (msg.isOutgoing) "You" else msg.senderName ?: profile?.fullName,
                onDismiss = { viewerPdf = null },
            )
        }
    }

    ui.error?.let { err ->
        SettingsErrorBanner(err, onDismiss = actions.onDismissError)
    }
}
