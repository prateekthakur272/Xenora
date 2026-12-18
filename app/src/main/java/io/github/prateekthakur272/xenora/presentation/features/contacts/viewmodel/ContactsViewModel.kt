package io.github.prateekthakur272.xenora.presentation.features.contacts.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.usecase.ObserveContacts
import io.github.prateekthakur272.xenora.domain.usecase.OpenPrivateChat
import io.github.prateekthakur272.xenora.presentation.features.contacts.state.ContactsUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContactsViewModel @Inject constructor(
    observeContacts: ObserveContacts,
    private val openPrivateChat: OpenPrivateChat,
) : ViewModel() {
    private data class Local(val query: String = "", val opening: Boolean = false, val error: String? = null, val gaveUp: Boolean = false)
    private val local = MutableStateFlow(Local())

    val state: StateFlow<ContactsUiState> = combine(observeContacts(), local) { all, l ->
        val q = l.query.trim()
        val shown = if (q.isEmpty()) all else all.filter {
            it.fullName.contains(q, ignoreCase = true) || it.username?.contains(q.removePrefix("@"), ignoreCase = true) == true
        }
        ContactsUiState(shown, all.size, l.query, loading = all.isEmpty() && !l.gaveUp, opening = l.opening, error = l.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContactsUiState())

    init { viewModelScope.launch { delay(6_000); local.update { it.copy(gaveUp = true) } } }

    fun setQuery(q: String) = local.update { it.copy(query = q) }
    fun dismissError() = local.update { it.copy(error = null) }

    /** Opens (creating if needed) the chat with [userId], then reports its id. */
    fun open(userId: Long, onOpened: (chatId: Long) -> Unit) {
        if (local.value.opening) return
        local.update { it.copy(opening = true, error = null) }
        viewModelScope.launch {
            try {
                val chatId = openPrivateChat(userId)
                local.update { it.copy(opening = false) }
                onOpened(chatId)
            } catch (e: AppException) {
                local.update { it.copy(opening = false, error = e.message ?: "Couldn't open this chat") }
            }
        }
    }
}
