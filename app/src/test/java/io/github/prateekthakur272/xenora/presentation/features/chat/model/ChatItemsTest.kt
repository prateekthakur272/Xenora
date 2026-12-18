package io.github.prateekthakur272.xenora.presentation.features.chat.model

import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatItemsTest {
    private fun at(daysAgo: Int, hour: Int): Int = (Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -daysAgo); set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0)
    }.timeInMillis / 1000).toInt()

    private fun msg(id: Long, date: Int) =
        Message(id, 1, null, false, date, MessageContent.Text("m$id"), DeliveryStatus.Sent)

    @Test fun headerSitsAfterTheOldestMessageOfEachDay() {
        // newest first: two today, one yesterday
        val items = buildChatItems(listOf(msg(3, at(0, 12)), msg(2, at(0, 8)), msg(1, at(1, 20))))
        assertEquals(listOf("m3", "m2", "d" + (items[2] as ChatItem.DayHeader).day, "m1"), items.take(4).map { it.key })
        assertEquals("Today", (items[2] as ChatItem.DayHeader).label)
        assertEquals("Yesterday", (items[4] as ChatItem.DayHeader).label)
        assertEquals(5, items.size)
    }

    @Test fun closeMessagesFromTheSameSenderAreGrouped() {
        val base = at(0, 12)
        fun m(id: Long, dt: Int, out: Boolean, who: String? = null) =
            Message(id, 1, who, out, base + dt, MessageContent.Text("m$id"), DeliveryStatus.Sent)
        // newest first: 4 (other), 3 and 2 (mine, 1 min apart), 1 (mine, 20 min before)
        val items = buildChatItems(listOf(m(4, 130, false), m(3, 70, true), m(2, 10, true), m(1, -1200, true)))
        val msgs = items.filterIsInstance<ChatItem.Msg>().associateBy { it.message.id }
        assertEquals(false to false, msgs[4]!!.groupedWithOlder to msgs[4]!!.groupedWithNewer)
        assertEquals(true to false, msgs[3]!!.groupedWithOlder to msgs[3]!!.groupedWithNewer)  // joins 2 above, nothing newer of mine
        assertEquals(false to true, msgs[2]!!.groupedWithOlder to msgs[2]!!.groupedWithNewer)  // 20 min gap to 1
        assertEquals(false to false, msgs[1]!!.groupedWithOlder to msgs[1]!!.groupedWithNewer)
    }

    @Test fun emptyListHasNoItems() = assertTrue(buildChatItems(emptyList()).isEmpty())

    @Test fun autoScrollsOnOutgoingAndNearbyIncomingMessages() {
        val incoming = Message(11, 1, null, false, 100, MessageContent.Text("hi"), DeliveryStatus.Sent)
        val outgoing = incoming.copy(isOutgoing = true)

        assertFalse(shouldAutoScrollToLatest(null, incoming, firstVisibleIndex = 0, isScrolling = false))
        assertFalse(shouldAutoScrollToLatest(11, incoming, firstVisibleIndex = 0, isScrolling = false))
        assertTrue(shouldAutoScrollToLatest(10, incoming, firstVisibleIndex = 1, isScrolling = false))
        assertFalse(shouldAutoScrollToLatest(10, incoming, firstVisibleIndex = 1, isScrolling = true))
        assertFalse(shouldAutoScrollToLatest(10, incoming, firstVisibleIndex = 6, isScrolling = false))
        assertTrue(shouldAutoScrollToLatest(10, outgoing, firstVisibleIndex = 6, isScrolling = false))
    }
}
