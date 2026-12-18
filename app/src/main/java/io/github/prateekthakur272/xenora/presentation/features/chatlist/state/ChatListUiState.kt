package io.github.prateekthakur272.xenora.presentation.features.chatlist.state

import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.domain.model.ChatFolder
import io.github.prateekthakur272.xenora.domain.model.matches

data class ChatListUiState(
    val chats: List<Chat> = emptyList(),
    val folders: List<ChatFolder> = emptyList(),
    val filter: ChatFilter = ChatFilter.All,
    val query: String = "",
    val loading: Boolean = true,
    val error: String? = null,
    /** What the "Archived chats" row shows; null when nothing is archived (the row is hidden). */
    val archive: ArchiveSummary? = null,
    /** Ids of archived chats, so search results can say which ones are archived. */
    val archivedIds: Set<Long> = emptySet(),
    /** Groups / Channels / Bots that exist in the main list, with their unread counts, for the tabs. */
    val categories: List<CategoryCount> = emptyList(),
    /** Chats picked by press-and-hold; non-empty means the list is in selection mode. */
    val selectedIds: Set<Long> = emptySet(),
) {
    val selecting: Boolean get() = selectedIds.isNotEmpty()
    val selectedChats: List<Chat> get() = chats.filter { it.id in selectedIds }
    /** Whether [chat] is in the archive (so it offers Unarchive), even when shown among search results. */
    fun inArchive(chat: Chat): Boolean = isArchive || chat.id in archivedIds
    val isArchive: Boolean get() = filter == ChatFilter.Archive
    val isSearching: Boolean get() = query.isNotBlank()
}

/** Summary of the archive for its row at the top of the chat list. */
data class ArchiveSummary(val chatCount: Int, val unreadChats: Int, val previewNames: List<String>)

/** Chats with unread messages come first in the preview, as in Telegram. Null for an empty archive. */
fun summarizeArchive(archived: List<Chat>, maxNames: Int = 3): ArchiveSummary? {
    if (archived.isEmpty()) return null
    val (unread, read) = archived.partition { it.unreadCount > 0 }
    return ArchiveSummary(
        chatCount = archived.size,
        unreadChats = unread.size,
        previewNames = (unread + read).take(maxNames).map { it.title },
    )
}

/** A built-in tab (Groups, Channels, Bots): how many chats it holds and how many of them have unread messages. */
data class CategoryCount(val filter: ChatFilter, val total: Int, val unreadChats: Int)

/** Only categories that have at least one chat get a tab, as in Telegram. */
fun categorize(chats: List<Chat>): List<CategoryCount> =
    listOf(ChatFilter.Groups, ChatFilter.Channels, ChatFilter.Bots).mapNotNull { f ->
        val inCategory = chats.filter { it.matches(f) }
        if (inCategory.isEmpty()) null else CategoryCount(f, inCategory.size, inCategory.count { it.unreadCount > 0 })
    }
