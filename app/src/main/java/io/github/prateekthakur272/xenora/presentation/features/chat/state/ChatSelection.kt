package io.github.prateekthakur272.xenora.presentation.features.chat.state

import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageActions
import io.github.prateekthakur272.xenora.domain.model.MessageContent

/** Aggregated Telegram menu capabilities for the currently selected chat messages. */
internal data class MessageSelectionSummary(
    val count: Int,
    val single: Message? = null,
    val canReply: Boolean = false,
    val canEdit: Boolean = false,
    val canPin: Boolean = false,
    val canGetLink: Boolean = false,
    val copyText: String? = null,
    val forwardableIds: List<Long> = emptyList(),
    val canHideSenderOnForward: Boolean = false,
    val deletableIds: List<Long> = emptyList(),
    val canDeleteForEveryone: Boolean = false,
    val canDeleteForMe: Boolean = false,
) {
    val canForward: Boolean get() = forwardableIds.isNotEmpty()
    val canDelete: Boolean get() = deletableIds.isNotEmpty()
    val hasMoreOptions: Boolean get() = canEdit || canPin || canGetLink
}

/**
 * Resolves which contextual actions apply to [selectedMessagesNewestFirst] given TDLib's per-message [actions].
 * Copied text and forwarded IDs are ordered chronologically (oldest to newest).
 */
internal fun summarizeMessageSelection(
    selectedMessagesNewestFirst: List<Message>,
    actions: Map<Long, MessageActions>,
): MessageSelectionSummary {
    if (selectedMessagesNewestFirst.isEmpty()) return MessageSelectionSummary(count = 0)

    val single = selectedMessagesNewestFirst.singleOrNull()
    val singleActions = single?.let { actions[it.id] }
    val chronological = selectedMessagesNewestFirst.asReversed()

    val copyParts = chronological.mapNotNull { message ->
        if (actions[message.id]?.canCopy != true) return@mapNotNull null
        when (val content = message.content) {
            is MessageContent.Text -> content.text.takeIf { it.isNotEmpty() }
            is MessageContent.Photo -> content.caption.takeIf { it.isNotBlank() }
            is MessageContent.Video -> content.caption.takeIf { it.isNotBlank() }
            is MessageContent.Document -> content.caption.takeIf { it.isNotBlank() }
            is MessageContent.Call -> null
            is MessageContent.Location -> "${content.displayTitle}: ${content.formattedCoordinates}"
            is MessageContent.Unsupported -> null
        }
    }

    val forwardable = chronological.filter { actions[it.id]?.canForward == true }
    val deletable = chronological.filter { m ->
        val act = actions[m.id]
        act != null && (act.canDeleteForMe || act.canDeleteForEveryone)
    }

    return MessageSelectionSummary(
        count = selectedMessagesNewestFirst.size,
        single = single,
        canReply = single != null && singleActions?.canReply == true,
        canEdit = single != null && single.content is MessageContent.Text && singleActions?.canEdit == true,
        canPin = single != null && singleActions?.canPin == true,
        canGetLink = single != null && singleActions?.canGetLink == true,
        copyText = copyParts.takeIf { it.isNotEmpty() }?.joinToString("\n"),
        forwardableIds = forwardable.map { it.id },
        canHideSenderOnForward = forwardable.isNotEmpty() && forwardable.all { actions[it.id]?.canCopy == true },
        deletableIds = deletable.map { it.id },
        canDeleteForEveryone = deletable.isNotEmpty() && deletable.all { actions[it.id]?.canDeleteForEveryone == true },
        canDeleteForMe = deletable.any { actions[it.id]?.canDeleteForMe == true },
    )
}
