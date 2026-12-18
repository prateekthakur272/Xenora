package io.github.prateekthakur272.xenora.presentation.features.chatlist.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.ChatListActions
import io.github.prateekthakur272.xenora.presentation.features.chatlist.viewmodel.ChatListViewModel

/** Connects [ChatListContent] to its ViewModel. */
@Composable
fun ChatListScreen(onOpenChat: (Long) -> Unit, onNewChat: () -> Unit = {}, onOpenSearch: () -> Unit = {}, showNewChatButton: Boolean = true, selectedChatId: Long? = null, viewModel: ChatListViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpenChat, onNewChat, onOpenSearch) {
        ChatListActions(
            onOpenChat = onOpenChat,
            onNewChat = onNewChat,
            onOpenSearch = onOpenSearch,
            onSelectFilter = viewModel::select,
            onQueryChange = viewModel::setQuery,
            onRetry = viewModel::retry,
            onLoadMore = viewModel::loadMore,
            onToggleSelect = viewModel::toggleSelect,
            onClearSelection = viewModel::clearSelection,
            onPin = viewModel::pinSelected,
            onMute = viewModel::muteSelected,
            onArchive = viewModel::archiveSelected,
            onMarkRead = viewModel::markSelectedRead,
            onDelete = viewModel::deleteSelected,
        )
    }
    ChatListContent(ui, viewModel.listState, actions, selectedChatId, showNewChatButton = showNewChatButton)
}
