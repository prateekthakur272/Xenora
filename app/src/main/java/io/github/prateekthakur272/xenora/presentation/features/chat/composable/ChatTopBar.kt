package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.greyPageCardColor
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.SecretChatStage
import io.github.prateekthakur272.xenora.domain.model.formatAutoDeleteDuration
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenu
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenuItem
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenuSection
import io.github.prateekthakur272.xenora.presentation.common.VerifiedBadge
import io.github.prateekthakur272.xenora.presentation.features.chat.state.MessageSelectionSummary
import io.github.prateekthakur272.xenora.presentation.media.Avatar

/**
 * A docked app bar: back button, avatar, name and a status line (who is typing, or what kind of chat this is), and a
 * menu button, with a hairline divider underneath. Tapping the title area opens the profile.
 */
@Composable
internal fun ChatTopBar(
    chat: Chat?,
    showBack: Boolean,
    onBack: () -> Unit,
    isSecretKeyVerified: Boolean = false,
    isSecretKeyChanged: Boolean = false,
    onOpenProfile: (() -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null,
    onToggleMute: (() -> Unit)? = null,
    onShowEncryptionKey: (() -> Unit)? = null,
    onOpenAutoDelete: (() -> Unit)? = null,
    onCloseSecretChat: (() -> Unit)? = null,
    onAskClearHistory: (() -> Unit)? = null,
    onAskDeleteChat: (() -> Unit)? = null,
    onShareContact: (() -> Unit)? = null,
    blocked: Boolean = false,
    onToggleBlock: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null,
) {
    var menu by remember { mutableStateOf(false) }
    val secret = chat?.secretChat
    val hasMenuActions = onOpenProfile != null ||
        onOpenSearch != null ||
        onToggleMute != null ||
        onShowEncryptionKey != null ||
        onOpenAutoDelete != null ||
        onCloseSecretChat != null ||
        onAskClearHistory != null ||
        onAskDeleteChat != null ||
        onShareContact != null ||
        onToggleBlock != null ||
        onReport != null

    Surface(Modifier.fillMaxWidth(), color = greyPageCardColor()) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBack) IconButton(onClick = onBack) { Icon(AppIcons.Back, "Back") }
                Row(
                    Modifier.weight(1f).fillMaxHeight()
                        .then(if (onOpenProfile != null) Modifier.clickable(onClick = onOpenProfile) else Modifier)
                        .padding(start = if (showBack) 4.dp else 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    chat?.let { Avatar(it.avatarFileId, it.title, 40.dp, isSavedMessages = it.isSavedMessages) }
                    Column(Modifier.weight(1f, fill = false)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (chat?.kind == ChatKind.Secret) {
                                Icon(
                                    if (isSecretKeyVerified && !isSecretKeyChanged) AppIcons.CheckCircle else AppIcons.Lock,
                                    contentDescription = if (isSecretKeyVerified) "Key verified" else "Secret chat",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSecretKeyChanged) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                chat?.title.orEmpty(), Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            if (chat?.isVerified == true) VerifiedBadge()
                        }
                        val typing = chat?.activity
                        val subtitle = typing ?: when {
                            secret != null -> when (secret.stage) {
                                SecretChatStage.Pending -> "Waiting to join…"
                                SecretChatStage.Closed -> "Secret chat closed"
                                SecretChatStage.Ready -> buildString {
                                    when {
                                        isSecretKeyChanged -> append("Key changed · Verify")
                                        isSecretKeyVerified -> append("Secret chat · Verified")
                                        else -> append("Secret chat")
                                    }
                                    if (secret.autoDeleteSeconds > 0) {
                                        append(" · ${formatAutoDeleteDuration(secret.autoDeleteSeconds)}")
                                    }
                                }
                            }
                            else -> buildString {
                                chat?.kind?.label()?.let { append(it) }
                                if (chat != null && chat.autoDeleteSeconds > 0) {
                                    if (isNotEmpty()) append(" · ")
                                    append("Auto-delete ${formatAutoDeleteDuration(chat.autoDeleteSeconds)}")
                                }
                            }.takeIf { it.isNotEmpty() }
                        }
                        if (subtitle != null) {
                            Text(
                                subtitle, style = MaterialTheme.typography.labelMedium, maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = when {
                                    typing != null -> MaterialTheme.colorScheme.primary
                                    isSecretKeyChanged -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
                if (hasMenuActions) {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(AppIcons.More, "More") }
                        AppPopupMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            if (onOpenSearch != null || onOpenProfile != null || onToggleMute != null || onShareContact != null) {
                                AppPopupMenuSection {
                                    if (onOpenSearch != null) {
                                        AppPopupMenuItem(
                                            text = "Search",
                                            icon = AppIcons.Search,
                                            onClick = { menu = false; onOpenSearch() },
                                        )
                                    }
                                    if (onOpenProfile != null) {
                                        AppPopupMenuItem(
                                            text = "View profile",
                                            icon = AppIcons.Contacts,
                                            onClick = { menu = false; onOpenProfile() },
                                        )
                                    }
                                    if (onToggleMute != null && chat != null) {
                                        val muted = chat.isMuted
                                        AppPopupMenuItem(
                                            text = if (muted) "Unmute notifications" else "Mute notifications",
                                            icon = if (muted) AppIcons.Bell else AppIcons.BellOff,
                                            onClick = { menu = false; onToggleMute() },
                                        )
                                    }
                                    if (onShareContact != null) {
                                        AppPopupMenuItem(
                                            text = "Share contact",
                                            icon = AppIcons.Share,
                                            onClick = { menu = false; onShareContact() },
                                        )
                                    }
                                }
                            }
                            if (onShowEncryptionKey != null || onOpenAutoDelete != null) {
                                AppPopupMenuSection {
                                    if (onShowEncryptionKey != null) {
                                        val keyLabel = when {
                                            isSecretKeyChanged -> "Verify new key"
                                            isSecretKeyVerified -> "Encryption key"
                                            else -> "Verify key"
                                        }
                                        AppPopupMenuItem(
                                            text = keyLabel,
                                            icon = if (isSecretKeyVerified && !isSecretKeyChanged) AppIcons.CheckCircle else AppIcons.Lock,
                                            onClick = { menu = false; onShowEncryptionKey() },
                                        )
                                    }
                                    if (onOpenAutoDelete != null) {
                                        val seconds = secret?.autoDeleteSeconds ?: chat?.autoDeleteSeconds ?: 0
                                        val timer = seconds.let(::formatAutoDeleteDuration)
                                        val label = if (secret != null) {
                                            if (timer != null) "Self-destruct ($timer)" else "Self-destruct timer"
                                        } else {
                                            if (timer != null) "Auto-delete ($timer)" else "Auto-delete"
                                        }
                                        AppPopupMenuItem(
                                            text = label,
                                            icon = AppIcons.Clock,
                                            onClick = { menu = false; onOpenAutoDelete() },
                                        )
                                    }
                                }
                            }
                            if (onAskClearHistory != null || onCloseSecretChat != null || onAskDeleteChat != null ||
                                onToggleBlock != null || onReport != null
                            ) {
                                AppPopupMenuSection {
                                    if (onAskClearHistory != null) {
                                        AppPopupMenuItem(
                                            text = "Clear chat",
                                            icon = AppIcons.ClearChat,
                                            destructive = true,
                                            onClick = { menu = false; onAskClearHistory() },
                                        )
                                    }
                                    if (onCloseSecretChat != null) {
                                        AppPopupMenuItem(
                                            text = "Close secret chat",
                                            icon = AppIcons.Lock,
                                            destructive = true,
                                            onClick = { menu = false; onCloseSecretChat() },
                                        )
                                    }
                                    if (onAskDeleteChat != null) {
                                        val (deleteLabel, deleteIcon) = when (chat?.kind) {
                                            ChatKind.Group -> "Leave group" to AppIcons.LogOut
                                            ChatKind.Channel -> "Leave channel" to AppIcons.LogOut
                                            else -> "Delete chat" to AppIcons.Delete
                                        }
                                        AppPopupMenuItem(
                                            text = deleteLabel,
                                            icon = deleteIcon,
                                            destructive = true,
                                            onClick = { menu = false; onAskDeleteChat() },
                                        )
                                    }
                                    if (onToggleBlock != null) {
                                        AppPopupMenuItem(
                                            text = if (blocked) "Unblock" else "Block",
                                            icon = AppIcons.Block,
                                            destructive = !blocked,
                                            onClick = { menu = false; onToggleBlock() },
                                        )
                                    }
                                    if (onReport != null) {
                                        AppPopupMenuItem(
                                            text = "Report",
                                            icon = AppIcons.Flag,
                                            destructive = true,
                                            onClick = { menu = false; onReport() },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** Inline search bar replacing [ChatTopBar] while searching messages inside the current chat. */
@Composable
internal fun ChatSearchTopBar(
    query: String,
    searching: Boolean,
    activeIndex: Int,
    totalResults: Int,
    onQueryChange: (String) -> Unit,
    onNextResult: () -> Unit,
    onPreviousResult: () -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Surface(Modifier.fillMaxWidth(), color = greyPageCardColor()) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) { Icon(AppIcons.Back, "Close search") }
                Box(
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            "Search in chat…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                }
                if (searching) {
                    AppLoader(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        size = 18.dp,
                        strokeWidth = 2.dp,
                    )
                } else if (query.isNotBlank()) {
                    Text(
                        text = if (totalResults > 0) "${activeIndex + 1}/$totalResults" else "0",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(onClick = onNextResult, enabled = totalResults > 1) {
                        Icon(
                            AppIcons.ArrowDown,
                            contentDescription = "Older match",
                            modifier = Modifier.graphicsLayer(rotationZ = 180f),
                        )
                    }
                    IconButton(onClick = onPreviousResult, enabled = totalResults > 1) {
                        Icon(AppIcons.ArrowDown, contentDescription = "Newer match")
                    }
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(AppIcons.Close, "Clear query")
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

private fun ChatKind.label(): String? = when (this) {
    ChatKind.Private -> null
    ChatKind.Group -> "Group"
    ChatKind.Channel -> "Channel"
    ChatKind.Secret -> "Secret chat"
}

/** Contextual action bar replacing [ChatTopBar] when one or more messages are selected. */
@Composable
internal fun ChatSelectionTopBar(
    summary: MessageSelectionSummary,
    onClearSelection: () -> Unit,
    onReply: () -> Unit,
    onForward: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onCopyLink: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    var more by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxWidth(), color = greyPageCardColor()) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClearSelection) {
                    Icon(AppIcons.Close, "Cancel selection")
                }
                Text(
                    text = summary.count.toString(),
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (summary.canReply) {
                    IconButton(onClick = onReply) {
                        Icon(AppIcons.Reply, "Reply")
                    }
                }
                if (summary.canForward) {
                    IconButton(onClick = onForward) {
                        Icon(AppIcons.Forward, "Forward")
                    }
                }
                if (summary.copyText != null) {
                    IconButton(onClick = onCopy) {
                        Icon(AppIcons.Copy, "Copy")
                    }
                }
                if (summary.canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(AppIcons.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
                if (summary.hasMoreOptions) {
                    Box {
                        IconButton(onClick = { more = true }) {
                            Icon(AppIcons.More, "More options")
                        }
                        AppPopupMenu(expanded = more, onDismissRequest = { more = false }) {
                            if (summary.canEdit || summary.canPin) {
                                AppPopupMenuSection {
                                    if (summary.canEdit) {
                                        AppPopupMenuItem(
                                            text = "Edit",
                                            icon = AppIcons.Edit,
                                            onClick = { more = false; onEdit() },
                                        )
                                    }
                                    if (summary.canPin) {
                                        val pinned = summary.single?.isPinned == true
                                        AppPopupMenuItem(
                                            text = if (pinned) "Unpin" else "Pin",
                                            icon = AppIcons.Pin,
                                            onClick = { more = false; onPin() },
                                        )
                                    }
                                }
                            }
                            if (summary.canGetLink) {
                                AppPopupMenuSection {
                                    AppPopupMenuItem(
                                        text = "Copy link",
                                        icon = AppIcons.Link,
                                        onClick = { more = false; onCopyLink() },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
