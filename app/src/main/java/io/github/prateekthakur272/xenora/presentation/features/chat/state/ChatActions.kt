package io.github.prateekthakur272.xenora.presentation.features.chat.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.OutgoingAttachment
import io.github.prateekthakur272.xenora.presentation.features.profile.state.ProfileConfirm

/**
 * Everything the chat UI can ask for. The UI only calls these, so it can be drawn from plain data
 * ([ChatUiState]) in previews and tests without a ViewModel.
 */
@Stable
class ChatActions(
    val onBack: () -> Unit = {},
    /** Open the profile of the person in a private chat (user id = chat id). */
    val onOpenProfile: (userId: Long) -> Unit = {},
    val onLoadOlder: () -> Unit = {},
    val onSend: (String) -> Unit = {},
    val onPhoto: (path: String, width: Int, height: Int, caption: String) -> Unit = { _, _, _, _ -> },
    val onPhotoFailed: () -> Unit = {},
    val onAttach: (OutgoingAttachment, caption: String) -> Unit = { _, _ -> },
    val onAttachFailed: (String) -> Unit = {},
    val onTyping: () -> Unit = {},
    val onCancelCompose: () -> Unit = {},
    val onToggleSelect: (Message) -> Unit = {},
    val onClearSelection: () -> Unit = {},
    val onReply: (Message) -> Unit = {},
    val onQuickReply: (Message) -> Unit = onReply,
    val onEdit: (Message) -> Unit = {},
    val onTogglePin: (Message) -> Unit = {},
    val onCopyLink: (Message) -> Unit = {},
    val onOpenForward: (messageIds: List<Long>, canHideSender: Boolean) -> Unit = { _, _ -> },
    val onDismissForward: () -> Unit = {},
    val onForwardTo: (targetChat: Chat, hideSender: Boolean) -> Unit = { _, _ -> },
    val onDeleteSelected: (messageIds: List<Long>, forEveryone: Boolean) -> Unit = { _, _ -> },
    val onDismissError: () -> Unit = {},
    val onDismissNotice: () -> Unit = {},
    val onConsumedCopiedText: () -> Unit = {},
    val onShowEncryptionKey: () -> Unit = {},
    val onDismissEncryptionKey: () -> Unit = {},
    val onVerifyEncryptionKey: () -> Unit = {},
    val onRevokeEncryptionKey: () -> Unit = {},
    val onOpenAutoDelete: () -> Unit = {},
    val onDismissAutoDelete: () -> Unit = {},
    val onSelectAutoDelete: (seconds: Int) -> Unit = {},
    val onAskCloseSecret: () -> Unit = {},
    val onDismissCloseSecret: () -> Unit = {},
    val onConfirmCloseSecret: () -> Unit = {},
    val onToggleMute: () -> Unit = {},
    val onOpenSearch: () -> Unit = {},
    val onCloseSearch: () -> Unit = {},
    val onSearchQueryChange: (String) -> Unit = {},
    val onNextSearchResult: () -> Unit = {},
    val onPreviousSearchResult: () -> Unit = {},
    val onAskClearHistory: () -> Unit = {},
    val onDismissClearHistory: () -> Unit = {},
    val onConfirmClearHistory: (forEveryone: Boolean) -> Unit = {},
    val onAskDeleteChat: () -> Unit = {},
    val onDismissDeleteChat: () -> Unit = {},
    val onConfirmDeleteChat: (forEveryone: Boolean) -> Unit = {},
    val onAskPeerConfirm: (ProfileConfirm) -> Unit = {},
    val onDismissPeerConfirm: () -> Unit = {},
    val onConfirmBlock: () -> Unit = {},
    val onConfirmDeleteContact: () -> Unit = {},
    val onStartReport: () -> Unit = {},
    val onChooseReportOption: (ByteArray) -> Unit = {},
    val onSubmitReportText: (optionId: ByteArray, text: String) -> Unit = { _, _ -> },
    val onDismissReport: () -> Unit = {},
)
