package io.github.prateekthakur272.xenora.data.telegram

import org.drinkless.tdlib.TdApi

/** Message-level changes. The store does not cache message bodies; the UI applies these to what it loaded. */
sealed interface MessageEvent {
    val chatId: Long

    data class New(val message: TdApi.Message) : MessageEvent { override val chatId get() = message.chatId }
    data class ContentChanged(override val chatId: Long, val messageId: Long, val content: TdApi.MessageContent) : MessageEvent
    data class Edited(override val chatId: Long, val messageId: Long, val editDate: Int, val replyMarkup: TdApi.ReplyMarkup?) : MessageEvent
    data class Deleted(override val chatId: Long, val messageIds: LongArray, val permanent: Boolean, val fromCache: Boolean) : MessageEvent
    data class SendSucceeded(val message: TdApi.Message, val oldMessageId: Long) : MessageEvent { override val chatId get() = message.chatId }
    data class SendFailed(val message: TdApi.Message, val oldMessageId: Long, val error: TdApi.Error) : MessageEvent { override val chatId get() = message.chatId }
    data class InteractionInfo(override val chatId: Long, val messageId: Long, val info: TdApi.MessageInteractionInfo?) : MessageEvent
    data class Pinned(override val chatId: Long, val messageId: Long, val isPinned: Boolean) : MessageEvent
    data class Reactions(override val chatId: Long, val messageId: Long, val reactions: Array<TdApi.MessageReaction>) : MessageEvent
    data class OutboxRead(override val chatId: Long, val lastReadOutboxMessageId: Long) : MessageEvent
}
