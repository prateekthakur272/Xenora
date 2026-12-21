package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.mapper.TdMapper
import io.github.prateekthakur272.xenora.data.telegram.MessageEvent
import io.github.prateekthakur272.xenora.data.telegram.TdException
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageActions
import io.github.prateekthakur272.xenora.domain.model.MessageUpdate
import io.github.prateekthakur272.xenora.domain.model.OutgoingAttachment
import io.github.prateekthakur272.xenora.domain.model.SharedMediaFilter
import io.github.prateekthakur272.xenora.domain.repository.MessageRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.mapNotNull
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageRepositoryImpl @Inject constructor(
    private val client: TelegramClient,
    private val mapper: TdMapper,
) : MessageRepository {

    override suspend fun history(chatId: Long, fromMessageId: Long, limit: Int): List<Message> {
        var result = fetch(chatId, fromMessageId, limit)
        // TDLib may answer with only cached messages on the first call; ask once more.
        if (result.isEmpty() && fromMessageId == 0L) {
            delay(300)
            result = fetch(chatId, fromMessageId, limit)
        }
        return result
    }

    private suspend fun fetch(chatId: Long, fromMessageId: Long, limit: Int): List<Message> =
        client.request(TdApi.GetChatHistory(chatId, fromMessageId, 0, limit, false))
            .messages.orEmpty()
            .filter { it.id != fromMessageId }
            .map(mapper::message)

    override fun observeUpdates(chatId: Long): Flow<MessageUpdate> =
        client.store.messageEvents.filter { it.chatId == chatId }.mapNotNull { e ->
            when (e) {
                is MessageEvent.New -> MessageUpdate.Added(mapper.message(e.message))
                is MessageEvent.ContentChanged -> MessageUpdate.ContentChanged(e.chatId, e.messageId, mapper.content(e.content))
                is MessageEvent.Edited -> MessageUpdate.Edited(e.chatId, e.messageId)
                is MessageEvent.Deleted -> if (e.permanent) MessageUpdate.Deleted(e.chatId, e.messageIds.toSet()) else null
                is MessageEvent.SendSucceeded -> MessageUpdate.Sent(mapper.message(e.message), e.oldMessageId)
                is MessageEvent.SendFailed -> MessageUpdate.SendFailed(e.chatId, e.message.id)
                is MessageEvent.Pinned -> MessageUpdate.Pinned(e.chatId, e.messageId, e.isPinned)
                is MessageEvent.OutboxRead -> MessageUpdate.OutboxRead(e.chatId, e.lastReadOutboxMessageId)
                is MessageEvent.InteractionInfo, is MessageEvent.Reactions -> null
            }
        }

    private fun input(text: String) = TdApi.InputMessageText(TdApi.FormattedText(text, emptyArray()), null, false)

    private fun sendOptions() = TdApi.MessageSendOptions().apply {
        disableNotification = false
        fromBackground = false
    }

    override suspend fun sendText(chatId: Long, text: String, replyToMessageId: Long?) {
        val reply = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, null) }
        client.request(TdApi.SendMessage(chatId, null, reply, sendOptions(), null, input(text)))
    }

    override suspend fun sendPhoto(chatId: Long, localPath: String, width: Int, height: Int, caption: String, replyToMessageId: Long?) {
        val reply = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, null) }
        val photo = TdApi.InputPhoto(TdApi.InputFileLocal(localPath), null, null, IntArray(0), width, height)
        val content = TdApi.InputMessagePhoto(photo, TdApi.FormattedText(caption, emptyArray()), false, null, false)
        client.request(TdApi.SendMessage(chatId, null, reply, sendOptions(), null, content))
    }

    override suspend fun sendAttachment(chatId: Long, attachment: OutgoingAttachment, caption: String, replyToMessageId: Long?) {
        val reply = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, null) }
        val text = TdApi.FormattedText(caption, emptyArray())
        val content: TdApi.InputMessageContent = when (attachment) {
            is OutgoingAttachment.Video -> TdApi.InputMessageVideo(
                TdApi.InputVideo(
                    TdApi.InputFileLocal(attachment.path), null, null, 0, IntArray(0),
                    attachment.durationSeconds, attachment.width, attachment.height, true,
                ),
                text, false, null, false,
            )
            is OutgoingAttachment.Audio -> TdApi.InputMessageAudio(
                TdApi.InputAudio(TdApi.InputFileLocal(attachment.path), null, attachment.durationSeconds, attachment.title, attachment.performer),
                text,
            )
            is OutgoingAttachment.File -> TdApi.InputMessageDocument(TdApi.InputDocument(TdApi.InputFileLocal(attachment.path), null, false), text)
            is OutgoingAttachment.Location -> TdApi.InputMessageLocation(TdApi.Location(attachment.latitude, attachment.longitude, 0.0))
            is OutgoingAttachment.Contact -> TdApi.InputMessageContact(
                TdApi.Contact(attachment.phoneNumber, attachment.firstName, attachment.lastName, "", 0L),
            )
        }
        client.request(TdApi.SendMessage(chatId, null, reply, sendOptions(), null, content))
    }

    override suspend fun actions(chatId: Long, messageId: Long): MessageActions {
        val p = client.request(TdApi.GetMessageProperties(chatId, messageId))
        return MessageActions(
            canReply = p.canBeReplied,
            canEdit = p.canBeEdited,
            canCopy = p.canBeCopied,
            canDeleteForMe = p.canBeDeletedOnlyForSelf,
            canDeleteForEveryone = p.canBeDeletedForAllUsers,
            canForward = p.canBeForwarded,
            canPin = p.canBePinned,
            canGetLink = p.canGetLink,
        )
    }

    override suspend fun editText(chatId: Long, messageId: Long, text: String) {
        client.request(TdApi.EditMessageText(chatId, messageId, null, input(text)))
    }

    override suspend fun delete(chatId: Long, messageIds: List<Long>, forEveryone: Boolean) {
        client.request(TdApi.DeleteMessages(chatId, messageIds.toLongArray(), forEveryone))
    }

    override suspend fun forward(fromChatId: Long, toChatId: Long, messageIds: List<Long>, sendCopy: Boolean) {
        if (messageIds.isEmpty()) return
        val ordered = messageIds.sorted().toLongArray()
        val copyOnly = sendCopy || client.store.chat(toChatId)?.type is TdApi.ChatTypeSecret
        client.request(TdApi.ForwardMessages(toChatId, null, fromChatId, ordered, sendOptions(), copyOnly, false))
    }

    override suspend fun setPinned(chatId: Long, messageId: Long, pinned: Boolean) {
        if (pinned) client.request(TdApi.PinChatMessage(chatId, messageId, false, false))
        else client.request(TdApi.UnpinChatMessage(chatId, messageId))
    }

    override suspend fun messageLink(chatId: Long, messageId: Long): String =
        client.request(TdApi.GetMessageLink(chatId, messageId, 0, 0, "", false, false)).link

    override suspend fun searchMessages(chatId: Long, query: String): List<Message> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val isSecret = client.store.chat(chatId)?.type is TdApi.ChatTypeSecret
        val raw = if (isSecret) {
            client.request(TdApi.SearchSecretMessages(chatId, trimmed, "", 50, null)).messages
        } else {
            client.request(TdApi.SearchChatMessages(chatId, null, trimmed, null, 0, 0, 50, null)).messages
        }
        return raw.orEmpty().map(mapper::message)
    }

    override suspend fun sharedMedia(
        chatId: Long,
        filter: SharedMediaFilter,
        fromMessageId: Long,
        limit: Int,
    ): List<Message> {
        if (client.store.chat(chatId)?.type is TdApi.ChatTypeSecret) return emptyList()
        val tdFilter: TdApi.SearchMessagesFilter = when (filter) {
            SharedMediaFilter.Media -> TdApi.SearchMessagesFilterPhotoAndVideo()
            SharedMediaFilter.Files -> TdApi.SearchMessagesFilterDocument()
            SharedMediaFilter.Links -> TdApi.SearchMessagesFilterUrl()
        }
        return try {
            client.request(TdApi.SearchChatMessages(chatId, null, "", null, fromMessageId, 0, limit, tdFilter))
                .messages.orEmpty()
                .filter { it.id != fromMessageId }
                .map(mapper::message)
        } catch (_: TdException) {
            emptyList()
        }
    }

    override suspend fun sendTyping(chatId: Long) {
        client.request(TdApi.SendChatAction(chatId, null, null, TdApi.ChatActionTyping()))
    }

    override suspend fun markRead(chatId: Long, messageIds: List<Long>) {
        client.request(TdApi.ViewMessages(chatId, messageIds.toLongArray(), null, true))
    }
}
