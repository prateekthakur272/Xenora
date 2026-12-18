package io.github.prateekthakur272.xenora.presentation.features.contacts.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.contacts.state.ContactsActions
import io.github.prateekthakur272.xenora.presentation.features.contacts.viewmodel.ContactsViewModel

/** Connects [ContactsContent] to its ViewModel. [onOpenChat] gets the id of the chat with the tapped contact. */
@Composable
fun ContactsScreen(onOpenChat: (chatId: Long) -> Unit, viewModel: ContactsViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpenChat) {
        ContactsActions(
            onQueryChange = viewModel::setQuery,
            onOpenContact = { userId -> viewModel.open(userId, onOpenChat) },
            onDismissError = viewModel::dismissError,
        )
    }
    ContactsContent(ui, actions)
}
