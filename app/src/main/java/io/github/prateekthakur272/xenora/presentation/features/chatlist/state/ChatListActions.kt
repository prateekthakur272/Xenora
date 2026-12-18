package io.github.prateekthakur272.xenora.presentation.features.chatlist.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.ChatFilter

/** Everything the chat list UI can ask for, so it can be drawn from plain data in previews and tests. */
@Stable
class ChatListActions(
    val onOpenChat: (Long) -> Unit = {},
    /** The compose button: pick someone to message. */
    val onNewChat: () -> Unit = {},
    /** The search pill: open the dedicated search view. */
    val onOpenSearch: () -> Unit = {},
    val onSelectFilter: (ChatFilter) -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    /** Press-and-hold selection: toggle one chat in or out, or leave selection mode. */
    val onToggleSelect: (Long) -> Unit = {},
    val onClearSelection: () -> Unit = {},
    /** Actions on the selected chats. The [Boolean] is the new state (pinned, muted, archived). */
    val onPin: (pinned: Boolean) -> Unit = {},
    val onMute: (muted: Boolean) -> Unit = {},
    val onArchive: (archived: Boolean) -> Unit = {},
    val onMarkRead: (read: Boolean) -> Unit = {},
    val onDelete: (forEveryone: Boolean) -> Unit = {},
)
