package io.github.prateekthakur272.xenora.presentation.features.chat.model

import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.DayHeader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** One row in the chat list: a message, or a day separator. */
sealed interface ChatItem {
    val key: String
    /**
     * [groupedWithOlder] / [groupedWithNewer]: the message above / below is from the same sender, close in time,
     * on the same day. Grouped bubbles join up (flat corners, tight spacing) and only the first shows the sender.
     */
    data class Msg(
        val message: Message,
        val groupedWithOlder: Boolean = false,
        val groupedWithNewer: Boolean = false,
    ) : ChatItem { override val key get() = "m${message.id}" }
    data class DayHeader(val label: String, val day: Int) : ChatItem { override val key get() = "d$day" }
}

private fun dayNumber(unixSeconds: Int): Int {
    val c = Calendar.getInstance().apply { timeInMillis = unixSeconds * 1000L }
    return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
}

private fun dayLabel(unixSeconds: Int, now: Calendar = Calendar.getInstance()): String {
    val today = now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR)
    val day = dayNumber(unixSeconds)
    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        .let { it.get(Calendar.YEAR) * 1000 + it.get(Calendar.DAY_OF_YEAR) }
    val sameYear = day / 1000 == now.get(Calendar.YEAR)
    return when (day) {
        today -> "Today"
        yesterday -> "Yesterday"
        else -> SimpleDateFormat(if (sameYear) "d MMMM" else "d MMMM yyyy", Locale.getDefault()).format(Date(unixSeconds * 1000L))
    }
}

/**
 * [messages] is newest first (the list is drawn reversed), so a day's header goes right
 * after that day's oldest message, which puts it visually above the day.
 */
fun buildChatItems(messages: List<Message>): List<ChatItem> {
    val out = ArrayList<ChatItem>(messages.size + 8)
    messages.forEachIndexed { i, m ->
        val newer = messages.getOrNull(i - 1)
        val older = messages.getOrNull(i + 1)
        out += ChatItem.Msg(m, groupedWithOlder = older != null && sameGroup(older, m), groupedWithNewer = newer != null && sameGroup(m, newer))
        val day = dayNumber(m.date)
        if (older == null || dayNumber(older.date) != day) out += ChatItem.DayHeader(dayLabel(m.date), day)
    }
    return out
}

/** Messages this close, from the same sender, on the same day, are drawn as one group. */
private const val GroupWindowSeconds = 5 * 60

private fun sameGroup(earlier: Message, later: Message): Boolean =
    earlier.isOutgoing == later.isOutgoing &&
        earlier.senderName == later.senderName &&
        later.date - earlier.date in 0..GroupWindowSeconds &&
        dayNumber(earlier.date) == dayNumber(later.date)

/**
 * Decides whether a reversed chat list should scroll to item `0` when [currentTop] changes:
 * - Always when the user just sent a new message (`currentTop.isOutgoing`).
 * - When an incoming message arrives and the viewport was already near the bottom (`firstVisibleIndex <= 2`)
 *   while the user isn't actively dragging.
 * - Never on initial load (`previousTopId == null`).
 */
internal fun shouldAutoScrollToLatest(
    previousTopId: Long?,
    currentTop: Message?,
    firstVisibleIndex: Int,
    isScrolling: Boolean,
): Boolean {
    if (previousTopId == null || currentTop == null || currentTop.id == previousTopId) return false
    return currentTop.isOutgoing || (!isScrolling && firstVisibleIndex <= 2)
}
