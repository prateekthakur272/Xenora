package io.github.prateekthakur272.xenora.presentation.features.chat.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.chat.state.ChatActions
import io.github.prateekthakur272.xenora.presentation.features.chat.viewmodel.ChatViewModel

/** Connects [ChatContent] to its ViewModel. */
@Composable
fun ChatScreen(onBack: () -> Unit, showBack: Boolean = true, onOpenProfile: (userId: Long) -> Unit = {}, viewModel: ChatViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onOpenProfile) {
        ChatActions(
            onBack = onBack,
            onOpenProfile = onOpenProfile,
            onLoadOlder = viewModel::loadOlder,
            onSend = viewModel::submit,
            onPhoto = viewModel::sendPhoto,
            onPhotoFailed = { viewModel.reportError("Couldn't read that image") },
            onAttach = viewModel::sendAttachment,
            onAttachFailed = viewModel::reportError,
            onTyping = viewModel::onTyping,
            onCancelCompose = viewModel::cancelCompose,
            onToggleSelect = viewModel::toggleSelect,
            onClearSelection = viewModel::clearSelection,
            onReply = viewModel::startReply,
            onQuickReply = viewModel::quickReply,
            onEdit = viewModel::startEdit,
            onTogglePin = viewModel::togglePin,
            onCopyLink = viewModel::copyLink,
            onOpenForward = viewModel::openForward,
            onDismissForward = viewModel::dismissForward,
            onForwardTo = viewModel::forwardTo,
            onDeleteSelected = viewModel::deleteSelected,
            onDismissError = viewModel::dismissError,
            onDismissNotice = viewModel::dismissNotice,
            onConsumedCopiedText = viewModel::consumeCopiedText,
            onShowEncryptionKey = viewModel::showEncryptionKey,
            onDismissEncryptionKey = viewModel::dismissEncryptionKey,
            onVerifyEncryptionKey = viewModel::verifyEncryptionKey,
            onRevokeEncryptionKey = viewModel::revokeEncryptionKey,
            onOpenAutoDelete = viewModel::openAutoDelete,
            onDismissAutoDelete = viewModel::dismissAutoDelete,
            onSelectAutoDelete = viewModel::selectAutoDelete,
            onAskCloseSecret = viewModel::askCloseSecret,
            onDismissCloseSecret = viewModel::dismissCloseSecret,
            onConfirmCloseSecret = viewModel::confirmCloseSecret,
            onToggleMute = viewModel::toggleMute,
            onOpenSearch = viewModel::openSearch,
            onCloseSearch = viewModel::closeSearch,
            onSearchQueryChange = viewModel::setSearchQuery,
            onNextSearchResult = viewModel::nextSearchResult,
            onPreviousSearchResult = viewModel::previousSearchResult,
            onAskClearHistory = viewModel::askClearHistory,
            onDismissClearHistory = viewModel::dismissClearHistory,
            onConfirmClearHistory = viewModel::confirmClearHistory,
            onAskDeleteChat = viewModel::askDeleteChat,
            onDismissDeleteChat = viewModel::dismissDeleteChat,
            onConfirmDeleteChat = { forEveryone -> viewModel.confirmDeleteChat(forEveryone, onBack) },
            onAskPeerConfirm = viewModel::askPeerConfirm,
            onDismissPeerConfirm = viewModel::dismissPeerConfirm,
            onConfirmBlock = viewModel::toggleBlock,
            onConfirmDeleteContact = viewModel::deleteContact,
            onStartReport = viewModel::startReport,
            onChooseReportOption = viewModel::chooseReportOption,
            onSubmitReportText = viewModel::submitReportText,
            onDismissReport = viewModel::dismissReport,
        )
    }
    ChatContent(ui, actions, showBack)
}
