package io.github.prateekthakur272.xenora.presentation.features.calls.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsActions
import io.github.prateekthakur272.xenora.presentation.features.calls.viewmodel.CallsViewModel

/** Connects [CallsContent] to its ViewModel. Tapping a call opens the chat it happened in. */
@Composable
fun CallsScreen(onOpenChat: (chatId: Long) -> Unit, viewModel: CallsViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpenChat) {
        CallsActions(
            onFilter = viewModel::setFilter,
            onLoadMore = viewModel::loadMore,
            onRetry = viewModel::reload,
            onOpenChat = onOpenChat,
        )
    }
    CallsContent(ui, actions)
}
