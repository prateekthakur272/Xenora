package io.github.prateekthakur272.xenora.domain

import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageActions
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.MessageUpdate
import io.github.prateekthakur272.xenora.domain.model.UrlPreview
import io.github.prateekthakur272.xenora.domain.model.applying
import io.github.prateekthakur272.xenora.domain.repository.MessageRepository
import io.github.prateekthakur272.xenora.domain.usecase.SearchChatMessages
import io.github.prateekthakur272.xenora.domain.usecase.SendTextMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private fun msg(id: Long, text: String = "m$id", status: DeliveryStatus = DeliveryStatus.Sent) =
    Message(id, 1, null, true, 0, MessageContent.Text(text), status)

class MessageReducerTest {
    private val list = listOf(msg(3), msg(2), msg(1))

    @Test fun addedKeepsNewestFirstAndIgnoresDuplicates() {
        assertEquals(listOf(4L, 3, 2, 1), list.applying(MessageUpdate.Added(msg(4))).map { it.id })
        assertEquals(list, list.applying(MessageUpdate.Added(msg(2))))
    }

    @Test fun sentReplacesPendingLocalMessage() {
        val pending = listOf(msg(-5, status = DeliveryStatus.Sending)) + list
        val result = pending.applying(MessageUpdate.Sent(msg(10), oldId = -5))
        assertEquals(listOf(10L, 3, 2, 1), result.map { it.id })
    }

    @Test fun deleteContentAndFailure() {
        assertEquals(listOf(3L, 1), list.applying(MessageUpdate.Deleted(1, setOf(2))).map { it.id })
        val edited = list.applying(MessageUpdate.ContentChanged(1, 2, MessageContent.Text("new")))
        assertEquals(MessageContent.Text("new"), edited.first { it.id == 2L }.content)
        assertEquals(DeliveryStatus.Failed, list.applying(MessageUpdate.SendFailed(1, 3)).first().status)
    }

    @Test fun outboxReadMarksSentOutgoingMessagesUpToLastReadId() {
        val mixed = listOf(
            msg(5, status = DeliveryStatus.Sending),
            msg(4, status = DeliveryStatus.Sent),
            Message(3, 1, null, isOutgoing = false, date = 0, content = MessageContent.Text("in"), status = DeliveryStatus.Sent),
            msg(2, status = DeliveryStatus.Sent),
            msg(1, status = DeliveryStatus.Failed),
        )
        val updated = mixed.applying(MessageUpdate.OutboxRead(chatId = 1, lastReadOutboxMessageId = 3))
        assertEquals(DeliveryStatus.Sending, updated.first { it.id == 5L }.status)
        assertEquals(DeliveryStatus.Sent, updated.first { it.id == 4L }.status)
        assertEquals(DeliveryStatus.Sent, updated.first { it.id == 3L }.status) // incoming unchanged
        assertEquals(DeliveryStatus.Read, updated.first { it.id == 2L }.status) // read!
        assertEquals(DeliveryStatus.Failed, updated.first { it.id == 1L }.status)
    }
}

class SendTextMessageTest {
    private class Fake : MessageRepository {
        val sent = mutableListOf<String>()
        val queries = mutableListOf<String>()
        override suspend fun history(chatId: Long, fromMessageId: Long, limit: Int) = emptyList<Message>()
        override fun observeUpdates(chatId: Long): Flow<MessageUpdate> = emptyFlow()
        override suspend fun sendText(chatId: Long, text: String, replyToMessageId: Long?) { sent += text }
        override suspend fun sendPhoto(chatId: Long, localPath: String, width: Int, height: Int, caption: String, replyToMessageId: Long?) {}
        override suspend fun sendAttachment(chatId: Long, attachment: io.github.prateekthakur272.xenora.domain.model.OutgoingAttachment, caption: String, replyToMessageId: Long?) {}
        override suspend fun actions(chatId: Long, messageId: Long) = MessageActions(true, true, true, true, true)
        override suspend fun editText(chatId: Long, messageId: Long, text: String) {}
        override suspend fun delete(chatId: Long, messageIds: List<Long>, forEveryone: Boolean) {}
        override suspend fun forward(fromChatId: Long, toChatId: Long, messageIds: List<Long>, sendCopy: Boolean) {}
        override suspend fun setPinned(chatId: Long, messageId: Long, pinned: Boolean) {}
        override suspend fun messageLink(chatId: Long, messageId: Long): String = "https://t.me/c/1/$messageId"
        override suspend fun searchMessages(chatId: Long, query: String): List<Message> {
            queries += query
            return listOf(msg(1, query))
        }
        override suspend fun sendTyping(chatId: Long) {}
        override suspend fun markRead(chatId: Long, messageIds: List<Long>) {}
    }

    @Test fun blankIsIgnoredAndTextIsTrimmed() = runTest {
        val fake = Fake()
        val send = SendTextMessage(fake)
        send(1, "   ")
        send(1, "  hi  ")
        assertEquals(listOf("hi"), fake.sent)
    }

    @Test fun searchTrimsQueryAndDelegates() = runTest {
        val fake = Fake()
        val hits = SearchChatMessages(fake)(1, "  invoice  ")
        assertEquals(listOf("invoice"), fake.queries)
        assertEquals(1, hits.size)
    }

    @Test fun pdfDetectionAndUrlPreviewAttachment() {
        val pdfByMime = MessageContent.Document(1, "report", "application/pdf", 1024L, null, "")
        val pdfByExt = MessageContent.Document(2, "Slides.PDF", "application/octet-stream", 2048L, null, "")
        val zipDoc = MessageContent.Document(3, "archive.zip", "application/zip", 4096L, null, "")
        assertEquals(true, pdfByMime.isPdf)
        assertEquals(true, pdfByExt.isPdf)
        assertEquals(false, zipDoc.isPdf)

        val linkMsg = MessageContent.Text(
            "Check https://example.com",
            UrlPreview("https://example.com", "example.com", "Example", "Home", "Desc", null),
        )
        assertEquals("Example", linkMsg.urlPreview?.siteName)
    }
}
