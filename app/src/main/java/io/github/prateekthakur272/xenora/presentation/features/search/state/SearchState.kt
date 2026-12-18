package io.github.prateekthakur272.xenora.presentation.features.search.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.MessageHit
import io.github.prateekthakur272.xenora.domain.model.UserProfile

/** Which results the search view shows. */
enum class SearchFilter(val label: String) { All("All"), Chats("Chats"), Contacts("Contacts"), Messages("Messages") }

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.All,
    val chats: List<Chat> = emptyList(),
    val contacts: List<UserProfile> = emptyList(),
    val messages: List<MessageHit> = emptyList(),
    /** Each kind loads on its own, so the quick ones (chats, contacts) show before the slow one (messages). */
    val loadingChats: Boolean = false,
    val loadingContacts: Boolean = false,
    val loadingMessages: Boolean = false,
    val error: String? = null,
) {
    val searching: Boolean get() = query.isNotBlank()
    val loading: Boolean get() = loadingChats || loadingContacts || loadingMessages
    /** Contacts that already have a chat in the chat results are not listed twice (a private chat's id is the user's id). */
    val contactsOnly: List<UserProfile> get() = contacts.filter { c -> chats.none { it.id == c.id } }
    val showChats: Boolean get() = filter == SearchFilter.All || filter == SearchFilter.Chats
    val showContacts: Boolean get() = filter == SearchFilter.All || filter == SearchFilter.Contacts
    val showMessages: Boolean get() = filter == SearchFilter.All || filter == SearchFilter.Messages
    val hasResults: Boolean
        get() = (showChats && chats.isNotEmpty()) || (showContacts && contactsOnly.isNotEmpty()) || (showMessages && messages.isNotEmpty())
}

@Stable
class SearchActions(
    val onBack: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onFilter: (SearchFilter) -> Unit = {},
    val onOpenChat: (Long) -> Unit = {},
    val onOpenContact: (Long) -> Unit = {},
    val onDismissError: () -> Unit = {},
)
