package io.github.prateekthakur272.xenora.presentation.features.chatlist.state

import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArchiveSummaryTest {
    private fun chat(id: Long, title: String, unread: Int = 0) =
        Chat(id, title, ChatKind.Private, "", 0, unread, false, false, null)

    @Test fun emptyArchiveHasNoSummaryAndNoRow() = assertNull(summarizeArchive(emptyList()))

    @Test fun countsChatsAndUnreadChatsAndListsUnreadNamesFirst() {
        val s = summarizeArchive(listOf(chat(1, "Old friends"), chat(2, "Work", unread = 5), chat(3, "Family"), chat(4, "News", unread = 1)))!!
        assertEquals(4, s.chatCount)
        assertEquals(2, s.unreadChats)
        assertEquals(listOf("Work", "News", "Old friends"), s.previewNames)
    }

    @Test fun previewIsLimited() {
        val s = summarizeArchive((1L..6L).map { chat(it, "c$it") }, maxNames = 2)!!
        assertEquals(listOf("c1", "c2"), s.previewNames)
    }

    @Test fun categoriesCountUnreadChatsAndSkipEmptyOnes() {
        val chats = listOf(
            chat(1, "A", unread = 3), chat(2, "B").copy(kind = ChatKind.Group, unreadCount = 2), chat(3, "C").copy(kind = ChatKind.Group),
            chat(4, "News").copy(kind = ChatKind.Channel, unreadCount = 9), chat(5, "Bot").copy(isBot = true),
        )
        val c = categorize(chats).associateBy { it.filter }
        assertEquals(2 to 1, c[io.github.prateekthakur272.xenora.domain.model.ChatFilter.Groups]!!.let { it.total to it.unreadChats })
        assertEquals(1 to 1, c[io.github.prateekthakur272.xenora.domain.model.ChatFilter.Channels]!!.let { it.total to it.unreadChats })
        assertEquals(1 to 0, c[io.github.prateekthakur272.xenora.domain.model.ChatFilter.Bots]!!.let { it.total to it.unreadChats })
        assertEquals(emptyList<CategoryCount>(), categorize(listOf(chat(1, "Just a person"))))
    }
}
