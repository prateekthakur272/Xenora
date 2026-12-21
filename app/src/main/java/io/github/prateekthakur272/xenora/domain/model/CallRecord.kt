package io.github.prateekthakur272.xenora.domain.model

/** One entry of the call history: a call with a person, newest first in lists. */
data class CallRecord(
    val messageId: Long,
    /** The private chat the call happened in; a private chat's id is the other person's user id. */
    val chatId: Long,
    val name: String,
    val avatarFileId: Int?,
    val isOutgoing: Boolean,
    val call: MessageContent.Call,
    /** Unix seconds. */
    val date: Int,
) {
    val isMissed: Boolean get() = !isOutgoing && call.reason == CallEndReason.Missed
}

/** A page of call history; [nextOffset] is empty when there is nothing older. */
data class CallPage(val calls: List<CallRecord>, val nextOffset: String)
