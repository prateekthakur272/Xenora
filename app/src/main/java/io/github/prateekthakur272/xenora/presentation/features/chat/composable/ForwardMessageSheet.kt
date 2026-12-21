package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSheetHeader
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsToggleRow
import io.github.prateekthakur272.xenora.presentation.media.Avatar

/** Minimalist chat picker sheet for forwarding one or more selected messages, with optional sender hiding. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ForwardMessageSheet(
    count: Int,
    chats: List<Chat>,
    canHideSender: Boolean,
    forwarding: Boolean,
    onSelectChat: (chat: Chat, hideSender: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var hideSender by remember(canHideSender) { mutableStateOf(false) }
    val filtered = remember(chats, query) {
        val q = query.trim()
        if (q.isEmpty()) chats else chats.filter { it.title.contains(q, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!forwarding) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            SettingsSheetHeader(
                title = if (count <= 1) "Forward message" else "Forward $count messages",
                icon = AppIcons.Forward,
                subtitle = "Choose a recipient chat",
                trailing = {
                    if (forwarding) {
                        AppLoader(size = 20.dp, strokeWidth = 2.dp)
                    }
                },
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search chats") },
                singleLine = true,
                enabled = !forwarding,
                shape = RoundedCornerShape(14.dp),
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(AppIcons.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            )
            if (canHideSender) {
                SettingsToggleRow(
                    title = "Hide sender name",
                    subtitle = "Forward as a fresh copy without attribution",
                    icon = AppIcons.Info,
                    checked = hideSender,
                    onCheckedChange = { if (!forwarding) hideSender = it },
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (query.isBlank()) "No chats available" else "No matching chats",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(filtered, key = { it.id }) { chat ->
                        ForwardTargetRow(
                            chat = chat,
                            enabled = !forwarding,
                            onClick = { onSelectChat(chat, hideSender) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForwardTargetRow(chat: Chat, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(chat.avatarFileId, chat.title, 42.dp, isSavedMessages = chat.isSavedMessages)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (chat.kind == ChatKind.Secret) {
                    Icon(AppIcons.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    chat.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val kindLabel = when (chat.kind) {
                ChatKind.Secret -> "Secret chat"
                ChatKind.Group -> "Group"
                ChatKind.Channel -> "Channel"
                ChatKind.Private -> if (chat.isSavedMessages) "Cloud storage" else if (chat.isBot) "Bot" else "Direct message"
            }
            Text(
                kindLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(AppIcons.Forward, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
