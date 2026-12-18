package io.github.prateekthakur272.xenora.presentation.features.contacts.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.UserProfile

data class ContactsUiState(
    /** Contacts matching [query], A to Z. */
    val contacts: List<UserProfile> = emptyList(),
    val totalCount: Int = 0,
    val query: String = "",
    val loading: Boolean = true,
    /** Set while a chat with a tapped contact is being opened, so a second tap does nothing. */
    val opening: Boolean = false,
    val error: String? = null,
)

@Stable
class ContactsActions(
    val onQueryChange: (String) -> Unit = {},
    val onOpenContact: (userId: Long) -> Unit = {},
    val onDismissError: () -> Unit = {},
)
