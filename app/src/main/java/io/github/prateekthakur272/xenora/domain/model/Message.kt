package io.github.prateekthakur272.xenora.domain.model

/** Link preview metadata attached to a text message by Telegram. */
data class UrlPreview(
    val url: String,
    val displayUrl: String,
    val siteName: String?,
    val title: String?,
    val description: String?,
    val thumbnailFileId: Int?,
)

sealed interface MessageContent {
    data class Text(val text: String, val urlPreview: UrlPreview? = null) : MessageContent
    data class Photo(
        val fileId: Int,
        val width: Int,
        val height: Int,
        val caption: String,
        val thumbnailFileId: Int? = null,
        val miniThumbnail: ByteArray? = null,
    ) : MessageContent {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Photo) return false
            return fileId == other.fileId &&
                width == other.width &&
                height == other.height &&
                caption == other.caption &&
                thumbnailFileId == other.thumbnailFileId &&
                miniThumbnail.contentEquals(other.miniThumbnail)
        }

        override fun hashCode(): Int {
            var result = fileId
            result = 31 * result + width
            result = 31 * result + height
            result = 31 * result + caption.hashCode()
            result = 31 * result + (thumbnailFileId ?: 0)
            result = 31 * result + (miniThumbnail?.contentHashCode() ?: 0)
            return result
        }
    }

    data class Video(
        val fileId: Int,
        val thumbnailFileId: Int?,
        val width: Int,
        val height: Int,
        val durationSeconds: Int,
        val fileSizeBytes: Long,
        val mimeType: String,
        val fileName: String,
        val caption: String,
        val miniThumbnail: ByteArray? = null,
        val supportsStreaming: Boolean = false,
    ) : MessageContent {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Video) return false
            return fileId == other.fileId &&
                thumbnailFileId == other.thumbnailFileId &&
                width == other.width &&
                height == other.height &&
                durationSeconds == other.durationSeconds &&
                fileSizeBytes == other.fileSizeBytes &&
                mimeType == other.mimeType &&
                fileName == other.fileName &&
                caption == other.caption &&
                miniThumbnail.contentEquals(other.miniThumbnail) &&
                supportsStreaming == other.supportsStreaming
        }

        override fun hashCode(): Int {
            var result = fileId
            result = 31 * result + (thumbnailFileId ?: 0)
            result = 31 * result + width
            result = 31 * result + height
            result = 31 * result + durationSeconds
            result = 31 * result + fileSizeBytes.hashCode()
            result = 31 * result + mimeType.hashCode()
            result = 31 * result + fileName.hashCode()
            result = 31 * result + caption.hashCode()
            result = 31 * result + (miniThumbnail?.contentHashCode() ?: 0)
            result = 31 * result + supportsStreaming.hashCode()
            return result
        }
    }
    data class Document(
        val fileId: Int,
        val fileName: String,
        val mimeType: String,
        val fileSizeBytes: Long,
        val thumbnailFileId: Int?,
        val caption: String,
    ) : MessageContent {
        val isPdf: Boolean
            get() = mimeType.equals("application/pdf", ignoreCase = true) ||
                fileName.endsWith(".pdf", ignoreCase = true)
    }
    /** Anything not rendered yet; [label] is e.g. "Voice message". */
    data class Unsupported(val label: String) : MessageContent
}

/** The message this one answers, shown as a quote above the text. */
data class Reply(val messageId: Long, val author: String?, val preview: String)

/** What the user may do with one message (Telegram decides, per message). */
data class MessageActions(
    val canReply: Boolean,
    val canEdit: Boolean,
    val canCopy: Boolean,
    val canDeleteForMe: Boolean,
    val canDeleteForEveryone: Boolean,
    val canForward: Boolean = false,
    val canPin: Boolean = false,
    val canGetLink: Boolean = false,
)

enum class DeliveryStatus { Sending, Failed, Sent, Read }

data class Message(
    val id: Long,
    val chatId: Long,
    val senderName: String?,
    val isOutgoing: Boolean,
    /** Unix seconds. */
    val date: Int,
    val content: MessageContent,
    val status: DeliveryStatus,
    val isEdited: Boolean = false,
    val isPinned: Boolean = false,
    val replyTo: Reply? = null,
    val forwardedFrom: String? = null,
)

/** Changes to apply to an already loaded message list. */
sealed interface MessageUpdate {
    val chatId: Long
    data class Added(val message: Message) : MessageUpdate { override val chatId get() = message.chatId }
    data class ContentChanged(override val chatId: Long, val messageId: Long, val content: MessageContent) : MessageUpdate
    data class Edited(override val chatId: Long, val messageId: Long) : MessageUpdate
    data class Deleted(override val chatId: Long, val messageIds: Set<Long>) : MessageUpdate
    /** A pending local message got its real server id. */
    data class Sent(val message: Message, val oldId: Long) : MessageUpdate { override val chatId get() = message.chatId }
    data class SendFailed(override val chatId: Long, val messageId: Long) : MessageUpdate
    data class Pinned(override val chatId: Long, val messageId: Long, val isPinned: Boolean) : MessageUpdate
    data class OutboxRead(override val chatId: Long, val lastReadOutboxMessageId: Long) : MessageUpdate
}

/** Applies [update] to a list ordered newest first. Pure, so it is easy to test. */
fun List<Message>.applying(update: MessageUpdate): List<Message> = when (update) {
    is MessageUpdate.Added ->
        if (any { it.id == update.message.id }) this
        else (this + update.message).sortedByDescending { it.id }
    is MessageUpdate.ContentChanged -> map { if (it.id == update.messageId) it.copy(content = update.content) else it }
    is MessageUpdate.Edited -> map { if (it.id == update.messageId) it.copy(isEdited = true) else it }
    is MessageUpdate.Deleted -> filterNot { it.id in update.messageIds }
    is MessageUpdate.Sent ->
        (filterNot { it.id == update.oldId || it.id == update.message.id } + update.message).sortedByDescending { it.id }
    is MessageUpdate.SendFailed -> map { if (it.id == update.messageId) it.copy(status = DeliveryStatus.Failed) else it }
    is MessageUpdate.Pinned -> map { if (it.id == update.messageId) it.copy(isPinned = update.isPinned) else it }
    is MessageUpdate.OutboxRead -> map {
        if (it.isOutgoing && it.status == DeliveryStatus.Sent && it.id <= update.lastReadOutboxMessageId) {
            it.copy(status = DeliveryStatus.Read)
        } else it
    }
}
