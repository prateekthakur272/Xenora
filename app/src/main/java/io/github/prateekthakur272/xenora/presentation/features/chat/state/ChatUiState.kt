package io.github.prateekthakur272.xenora.presentation.features.chat.state

import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageActions
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.presentation.features.profile.state.ProfileConfirm

data class ChatUiState(
    val chat: Chat? = null,
    /** Newest first. */
    val messages: List<Message> = emptyList(),
    val loading: Boolean = true,
    val loadingOlder: Boolean = false,
    val reachedStart: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val copiedText: String? = null,
    val replyingTo: Message? = null,
    val editing: Message? = null,
    val selectedIds: Set<Long> = emptySet(),
    val selectionActions: Map<Long, MessageActions> = emptyMap(),
    val forwardingIds: List<Long> = emptyList(),
    val canHideSenderOnForward: Boolean = false,
    val forwarding: Boolean = false,
    val forwardTargets: List<Chat> = emptyList(),
    val showEncryptionKey: Boolean = false,
    val isSecretKeyVerified: Boolean = false,
    val isSecretKeyChanged: Boolean = false,
    val showAutoDeletePicker: Boolean = false,
    val confirmCloseSecret: Boolean = false,
    val confirmClearHistory: Boolean = false,
    val confirmDeleteChat: Boolean = false,
    /** The other person in a private or secret chat, or null for groups and channels. */
    val peer: UserProfile? = null,
    val peerBlocked: Boolean = false,
    val confirmPeer: ProfileConfirm? = null,
    val report: ReportStep? = null,
    val searching: Boolean = false,
    val searchQuery: String = "",
    val searchingInProgress: Boolean = false,
    val searchResults: List<Message> = emptyList(),
    val activeSearchIndex: Int = 0,
) {
    val selecting: Boolean get() = selectedIds.isNotEmpty()
    val selectedMessages: List<Message> get() = messages.filter { it.id in selectedIds }
    val activeSearchMessage: Message? get() = searchResults.getOrNull(activeSearchIndex)
}
