package io.github.prateekthakur272.xenora.presentation.features.chat.state

import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageActions
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSelectionTest {
    private fun textMsg(id: Long, text: String, outgoing: Boolean = false) =
        Message(id, 1L, null, outgoing, 100 + id.toInt(), MessageContent.Text(text), DeliveryStatus.Sent)

    private fun photoMsg(id: Long, caption: String = "") =
        Message(id, 1L, null, false, 100 + id.toInt(), MessageContent.Photo(10, 100, 100, caption), DeliveryStatus.Sent)

    @Test fun singleSelectedMessageAllowsReplyEditCopyAndDelete() {
        val m = textMsg(5, "Hello", outgoing = true)
        val summary = summarizeMessageSelection(
            listOf(m),
            mapOf(
                5L to MessageActions(
                    canReply = true,
                    canEdit = true,
                    canCopy = true,
                    canDeleteForMe = true,
                    canDeleteForEveryone = true,
                    canForward = true,
                    canPin = true,
                    canGetLink = true,
                ),
            ),
        )

        assertEquals(1, summary.count)
        assertTrue(summary.canReply)
        assertTrue(summary.canEdit)
        assertTrue(summary.canPin)
        assertTrue(summary.canGetLink)
        assertTrue(summary.canForward)
        assertTrue(summary.canHideSenderOnForward)
        assertTrue(summary.hasMoreOptions)
        assertEquals(listOf(5L), summary.forwardableIds)
        assertEquals("Hello", summary.copyText)
        assertTrue(summary.canDelete)
        assertTrue(summary.canDeleteForEveryone)
        assertTrue(summary.canDeleteForMe)
    }

    @Test fun multiSelectionHidesReplyAndEditAndCopiesChronologically() {
        // Newest-first order in UI list: 3 (photo caption), 2 (text), 1 (oldest text)
        val m3 = photoMsg(3, "Sunset")
        val m2 = textMsg(2, "Second", outgoing = false)
        val m1 = textMsg(1, "First", outgoing = true)
        val actions = mapOf(
            3L to MessageActions(canReply = true, canEdit = false, canCopy = true, canDeleteForMe = true, canDeleteForEveryone = false, canForward = true),
            2L to MessageActions(canReply = true, canEdit = false, canCopy = false, canDeleteForMe = true, canDeleteForEveryone = false, canForward = true),
            1L to MessageActions(canReply = true, canEdit = true, canCopy = true, canDeleteForMe = true, canDeleteForEveryone = true, canForward = true),
        )

        val summary = summarizeMessageSelection(listOf(m3, m2, m1), actions)

        assertEquals(3, summary.count)
        assertNull(summary.single)
        assertFalse(summary.canReply)
        assertFalse(summary.canEdit)
        assertFalse(summary.canPin)
        assertFalse(summary.canGetLink)
        assertTrue(summary.canForward)
        assertFalse(summary.canHideSenderOnForward)
        assertEquals(listOf(1L, 2L, 3L), summary.forwardableIds)
        assertEquals("First\nSunset", summary.copyText)
        assertEquals(listOf(1L, 2L, 3L), summary.deletableIds)
        // Only one of three couldn't be deleted for everyone -> must be false
        assertFalse(summary.canDeleteForEveryone)
        assertTrue(summary.canDeleteForMe)
    }

    @Test fun copyProtectedMessagesAreOmittedFromCopyText() {
        val m = textMsg(9, "Secret")
        val summary = summarizeMessageSelection(
            listOf(m),
            mapOf(9L to MessageActions(canReply = true, canEdit = false, canCopy = false, canDeleteForMe = true, canDeleteForEveryone = false)),
        )

        assertNull(summary.copyText)
        assertTrue(summary.canReply)
    }
}
