package io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.repository.OpenSourceLicenseRepository
import io.github.prateekthakur272.xenora.presentation.features.settings.state.LicenseDetailUiState
import io.github.prateekthakur272.xenora.presentation.navigation.Destination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LicenseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: OpenSourceLicenseRepository,
) : ViewModel() {
    private val libraryId: String = savedStateHandle.toRoute<Destination.LicenseDetail>().libraryId

    private val _state = MutableStateFlow(LicenseDetailUiState())
    val state: StateFlow<LicenseDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = LicenseDetailUiState(library = repo.byId(libraryId), loading = false)
        }
    }
}
