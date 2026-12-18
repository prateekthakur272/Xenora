package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.settings.state.LicensesActions
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.LicensesViewModel

/** Connects [LicensesContent] to its ViewModel. */
@Composable
fun LicensesScreen(
    onBack: () -> Unit,
    onOpenLibrary: (String) -> Unit,
    selectedLibraryId: String? = null,
    viewModel: LicensesViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onOpenLibrary) {
        LicensesActions(onBack = onBack, onQueryChange = viewModel::setQuery, onOpenLibrary = onOpenLibrary)
    }
    LicensesContent(ui, actions, selectedLibraryId = selectedLibraryId)
}
