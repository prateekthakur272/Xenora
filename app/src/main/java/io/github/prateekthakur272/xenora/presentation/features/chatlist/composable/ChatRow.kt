package io.github.prateekthakur272.xenora.presentation.features.chatlist.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.MessageStatusMark
import io.github.prateekthakur272.xenora.presentation.common.VerifiedBadge
import io.github.prateekthakur272.xenora.presentation.common.formatChatTime
import io.github.prateekthakur272.xenora.presentation.media.Avatar
import io.github.prateekthakur272.xenora.presentation.theme.secretChatAccentColor

/**
 * One conversation: avatar, name with the verified check, last message, delivery ticks and time, and either
 * the unread badge or a pin. A blue time and badge mean unread; muted chats stay grey.
 */
@Composable
internal fun ChatRow(
    chat: Chat, selected: Boolean, onClick: () -> Unit, archived: Boolean = false,
    /** Long press: starts (or extends) a multi-selection. */
    onLongClick: () -> Unit = {},
    /** This row is part of the current multi-selection: it is tinted and its avatar carries a check. */
    checked: Boolean = false,
) {
    val unread = chat.unreadCount > 0
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (checked) colors.primaryContainer else if (selected) colors.primaryContainer.copy(alpha = 0.7f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Avatar(chat.avatarFileId, chat.title, 56.dp, isSavedMessages = chat.isSavedMessages)
            if (checked) {
                Surface(
                    Modifier.align(Alignment.BottomEnd).size(22.dp), shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary,
                    border = BorderStroke(2.dp, colors.background),
                ) { Icon(AppIcons.Check, null, Modifier.padding(3.dp)) }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Title and badge take all the room the time and ticks leave, so those stay at the right edge.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    val isSecret = chat.kind == ChatKind.Secret
                    val secretColor = if (isSecret) secretChatAccentColor() else Color.Unspecified
                    if (isSecret) {
                        Icon(
                            AppIcons.Lock,
                            contentDescription = "Secret chat",
                            modifier = Modifier.padding(end = 5.dp).size(15.dp),
                            tint = secretColor,
                        )
                    }
                    Text(
                        chat.title, Modifier.weight(1f, fill = false),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = secretColor,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    )
                    if (chat.isVerified) {
                        Spacer(Modifier.size(5.dp))
                        VerifiedBadge()
                    }
                    if (chat.isMuted) {
                        Icon(
                            AppIcons.Mute,
                            contentDescription = "Muted",
                            modifier = Modifier.padding(start = 5.dp).size(14.dp),
                            tint = colors.onSurfaceVariant.copy(alpha = 0.65f),
                        )
                    }
                }
                if (archived) {
                    Text("Archived", Modifier.padding(end = 8.dp), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                chat.lastMessageStatus?.let { status ->
                    MessageStatusMark(
                        status,
                        color = if (status == DeliveryStatus.Read) colors.primary else colors.onSurfaceVariant,
                        errorColor = colors.error,
                        size = 16.dp,
                        modifier = Modifier.padding(end = 3.dp),
                    )
                }
                Text(
                    formatChatTime(chat.lastMessageDate),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (unread && !chat.isMuted) colors.primary else colors.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val typing = chat.activity
                Text(
                    typing ?: chat.lastMessagePreview,
                    Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (typing != null) colors.primary else colors.onSurfaceVariant,
                )
                when {
                    unread -> UnreadBadge(chat.unreadCount, chat.isMuted)
                    chat.isPinned -> Icon(AppIcons.Pin, "Pinned", Modifier.padding(start = 8.dp).size(18.dp), tint = colors.onSurfaceVariant.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
private fun UnreadBadge(count: Int, muted: Boolean) {
    Surface(
        Modifier.padding(start = 8.dp),
        shape = CircleShape,
        color = if (muted) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
    ) {
        Box(Modifier.widthIn(min = 22.dp).padding(horizontal = 7.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
            Text(
                if (count > 999) "999+" else count.toString(),
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary, textAlign = TextAlign.Center,
            )
        }
    }
}
