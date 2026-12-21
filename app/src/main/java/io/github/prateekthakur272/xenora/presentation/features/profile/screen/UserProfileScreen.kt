package io.github.prateekthakur272.xenora.presentation.features.profile.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.profile.state.UserProfileActions
import io.github.prateekthakur272.xenora.presentation.features.profile.viewmodel.UserProfileViewModel

/** Connects [UserProfileContent] to its ViewModel. [onOpenChat] gets the id of the chat with this person. */
@Composable
fun UserProfileScreen(onBack: () -> Unit, onOpenChat: (chatId: Long) -> Unit, viewModel: UserProfileViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onOpenChat) {
        UserProfileActions(
            onBack = onBack,
            onMessage = { viewModel.openChat(onOpenChat) },
            onStartSecretChat = { viewModel.startSecretChat(onOpenChat) },
            onToggleMute = viewModel::toggleMute,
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
            onAskConfirm = viewModel::askConfirm,
            onDismissConfirm = viewModel::dismissConfirm,
            onConfirmBlock = viewModel::toggleBlock,
            onConfirmDeleteContact = viewModel::deleteContact,
            onConfirmDeleteChat = { forEveryone -> viewModel.deleteChat(forEveryone, onBack) },
            onStartReport = viewModel::startReport,
            onChooseReportOption = viewModel::chooseReportOption,
            onSubmitReportText = viewModel::submitReportText,
            onDismissReport = viewModel::dismissReport,
            onDismissNotice = viewModel::dismissNotice,
            onDismissError = viewModel::dismissError,
            onSelectMediaTab = viewModel::selectMediaTab,
            onLoadMoreMedia = viewModel::loadMoreMedia,
        )
    }
    UserProfileContent(ui, actions)
}
