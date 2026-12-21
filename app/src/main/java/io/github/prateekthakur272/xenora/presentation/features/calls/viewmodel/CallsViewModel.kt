package io.github.prateekthakur272.xenora.presentation.features.calls.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.usecase.LoadCallHistory
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsFilter
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CallsViewModel @Inject constructor(private val loadCalls: LoadCallHistory) : ViewModel() {
    private val _state = MutableStateFlow(CallsUiState())
    val state: StateFlow<CallsUiState> = _state.asStateFlow()

    private var nextOffset = ""
    private var exhausted = false
    private var job: Job? = null

    init { reload() }

    fun setFilter(filter: CallsFilter) {
        if (filter == _state.value.filter) return
        _state.update { CallsUiState(filter = filter) }
        reload()
    }

    fun reload() {
        job?.cancel()
        nextOffset = ""
        exhausted = false
        _state.update { it.copy(calls = emptyList(), loading = true, loadingMore = false, error = null) }
        load()
    }

    fun loadMore() {
        val s = _state.value
        if (exhausted || s.loading || s.loadingMore) return
        _state.update { it.copy(loadingMore = true) }
        load()
    }

    private fun load() {
        val missedOnly = _state.value.filter == CallsFilter.Missed
        job = viewModelScope.launch {
            try {
                val page = loadCalls(nextOffset, PAGE, missedOnly)
                nextOffset = page.nextOffset
                exhausted = page.nextOffset.isEmpty() || page.calls.isEmpty()
                _state.update { it.copy(calls = (it.calls + page.calls).distinctBy { c -> c.messageId }, loading = false, loadingMore = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, loadingMore = false, error = e.message ?: "Couldn't load calls") }
            }
        }
    }

    private companion object { const val PAGE = 30 }
}
