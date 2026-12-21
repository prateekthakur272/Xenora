package io.github.prateekthakur272.xenora.domain.model

/** One message found by a global search, with enough of its chat to show where it is from. */
data class MessageHit(
    val chatId: Long,
    val messageId: Long,
    val chatTitle: String,
    val chatAvatarFileId: Int?,
    /** Who wrote it, when that is not obvious (group chats and your own messages), else null. */
    val senderName: String?,
    val text: String,
    /** Unix seconds. */
    val date: Int,
    val isSavedMessages: Boolean = false,
)
