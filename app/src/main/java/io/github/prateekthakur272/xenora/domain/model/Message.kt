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
    /** Outcome of a Telegram voice or video call message. */
    data class Call(
        val isVideo: Boolean,
        val reason: CallEndReason,
        val durationSeconds: Int,
    ) : MessageContent {
        fun title(isOutgoing: Boolean): String = when (reason) {
            CallEndReason.Missed -> when {
                isOutgoing && isVideo -> "Cancelled video call"
                isOutgoing -> "Cancelled call"
                isVideo -> "Missed video call"
                else -> "Missed call"
            }
            CallEndReason.Declined -> if (isVideo) "Declined video call" else "Declined call"
            CallEndReason.UpgradedToGroup -> if (isVideo) "Group video call" else "Group call"
            CallEndReason.Completed, CallEndReason.Disconnected -> when {
                isOutgoing && isVideo -> "Outgoing video call"
                isOutgoing -> "Outgoing call"
                isVideo -> "Incoming video call"
                else -> "Incoming call"
            }
        }

        fun subtitle(isOutgoing: Boolean): String {
            val arrow = if (isOutgoing) "↗" else "↙"
            val detail = when (reason) {
                CallEndReason.Missed -> if (isOutgoing) "No answer" else "Missed"
                CallEndReason.Declined -> "Declined"
                CallEndReason.Disconnected -> "Disconnected"
                CallEndReason.UpgradedToGroup -> "Upgraded to group"
                CallEndReason.Completed -> formatCallDuration(durationSeconds)
            }
            return if (detail.isNotEmpty()) "$arrow $detail" else arrow
        }

        fun summary(isOutgoing: Boolean): String {
            val label = title(isOutgoing)
            val dur = if (reason == CallEndReason.Completed) formatCallDuration(durationSeconds) else ""
            return if (dur.isNotEmpty()) "$label · $dur" else label
        }
    }
    /** Shared GPS location or named venue message. */
    data class Location(
        val latitude: Double,
        val longitude: Double,
        val title: String? = null,
        val address: String? = null,
    ) : MessageContent {
        val displayTitle: String
            get() = title?.takeIf { it.isNotBlank() } ?: "Location"

        val formattedCoordinates: String
            get() = String.format(java.util.Locale.US, "%.5f, %.5f", latitude, longitude)

        val displaySubtitle: String
            get() = address?.takeIf { it.isNotBlank() } ?: formattedCoordinates

        val summary: String
            get() = title?.takeIf { it.isNotBlank() }?.let { "Location · $it" } ?: "Location"
    }
    /** Anything not rendered yet; [label] is e.g. "Voice message". */
    data class Unsupported(val label: String) : MessageContent
}

enum class CallEndReason {
    Completed,
    Missed,
    Declined,
    Disconnected,
    UpgradedToGroup,
}

fun formatCallDuration(totalSeconds: Int): String {
    if (totalSeconds <= 0) return ""
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        m > 0 && s > 0 -> "${m}m ${s}s"
        m > 0 -> "${m}m"
        else -> "${s}s"
    }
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

/** Categories shown in the shared media section of a profile. */
enum class SharedMediaFilter(val label: String) {
    Media("Media"),
    Files("Files"),
    Links("Links"),
}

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
