package io.github.prateekthakur272.xenora.presentation.features.search.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.search.state.SearchActions
import io.github.prateekthakur272.xenora.presentation.features.search.viewmodel.SearchViewModel

/** Connects [SearchContent] to its ViewModel. [onOpenChat] opens a conversation (for chats, contacts and messages alike). */
@Composable
fun SearchScreen(onBack: () -> Unit, onOpenChat: (Long) -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onOpenChat) {
        SearchActions(
            onBack = onBack,
            onQueryChange = viewModel::setQuery,
            onFilter = viewModel::setFilter,
            onOpenChat = onOpenChat,
            onOpenContact = { viewModel.openContact(it, onOpenChat) },
            onDismissError = viewModel::dismissError,
        )
    }
    SearchContent(ui, actions)
}
