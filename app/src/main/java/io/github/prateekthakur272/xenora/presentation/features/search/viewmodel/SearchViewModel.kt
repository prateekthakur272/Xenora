package io.github.prateekthakur272.xenora.presentation.features.search.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.usecase.OpenPrivateChat
import io.github.prateekthakur272.xenora.domain.usecase.SearchEverything
import io.github.prateekthakur272.xenora.presentation.features.search.state.SearchFilter
import io.github.prateekthakur272.xenora.presentation.features.search.state.SearchUiState
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val search: SearchEverything,
    private val openPrivateChat: OpenPrivateChat,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()
    private var job: Job? = null

    fun setQuery(q: String) {
        _state.update { it.copy(query = q) }
        job?.cancel()
        if (q.isBlank()) {
            _state.update { it.copy(chats = emptyList(), contacts = emptyList(), messages = emptyList(), loadingChats = false, loadingContacts = false, loadingMessages = false) }
            return
        }
        job = viewModelScope.launch {
            delay(DEBOUNCE_MS) // wait for a pause in typing, and a newer query cancels this one
            _state.update { it.copy(loadingChats = true, loadingContacts = true, loadingMessages = true, error = null) }
            // Three independent requests: each fills its section as soon as it answers.
            launch { run({ search.chats(q) }, { r, s -> s.copy(chats = r, loadingChats = false) }) { it.copy(loadingChats = false) } }
            launch { run({ search.contacts(q) }, { r, s -> s.copy(contacts = r, loadingContacts = false) }) { it.copy(loadingContacts = false) } }
            launch { run({ search.messages(q) }, { r, s -> s.copy(messages = r, loadingMessages = false) }) { it.copy(loadingMessages = false) } }
        }
    }

    private suspend fun <T> run(call: suspend () -> T, onResult: (T, SearchUiState) -> SearchUiState, onFail: (SearchUiState) -> SearchUiState) {
        try {
            val r = call()
            _state.update { onResult(r, it) }
        } catch (e: AppException) {
            _state.update { onFail(it).copy(error = e.message) }
        }
    }

    fun setFilter(f: SearchFilter) = _state.update { it.copy(filter = f) }
    fun dismissError() = _state.update { it.copy(error = null) }

    /** A contact may have no chat yet: make sure one exists, then hand over its id. */
    fun openContact(userId: Long, onOpen: (Long) -> Unit) {
        viewModelScope.launch {
            try { onOpen(openPrivateChat(userId)) } catch (e: AppException) { _state.update { it.copy(error = e.message) } }
        }
    }

    private companion object { const val DEBOUNCE_MS = 250L }
}
