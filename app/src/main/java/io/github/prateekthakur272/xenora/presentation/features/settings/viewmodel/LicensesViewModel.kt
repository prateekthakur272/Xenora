package io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.OpenSourceLibrary
import io.github.prateekthakur272.xenora.domain.repository.OpenSourceLicenseRepository
import io.github.prateekthakur272.xenora.presentation.features.settings.state.LicensesUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LicensesViewModel @Inject constructor(
    private val repo: OpenSourceLicenseRepository,
) : ViewModel() {
    private val loaded = MutableStateFlow<List<OpenSourceLibrary>?>(null)
    private val query = MutableStateFlow("")

    val state: StateFlow<LicensesUiState> = combine(loaded, query) { all, q ->
        if (all == null) {
            LicensesUiState(loading = true, query = q)
        } else {
            LicensesUiState(
                libraries = filterLibraries(all, q),
                totalCount = all.size,
                query = q,
                loading = false,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LicensesUiState())

    init {
        viewModelScope.launch { loaded.value = repo.all() }
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun libraryById(id: String): OpenSourceLibrary? = loaded.value?.firstOrNull { it.id == id }
}

internal fun filterLibraries(libraries: List<OpenSourceLibrary>, query: String): List<OpenSourceLibrary> {
    val q = query.trim()
    if (q.isEmpty()) return libraries
    return libraries.filter { lib ->
        lib.name.contains(q, ignoreCase = true) ||
            lib.id.contains(q, ignoreCase = true) ||
            lib.author?.contains(q, ignoreCase = true) == true ||
            lib.licenses.any { it.name.contains(q, ignoreCase = true) || it.spdxId?.contains(q, ignoreCase = true) == true }
    }
}
