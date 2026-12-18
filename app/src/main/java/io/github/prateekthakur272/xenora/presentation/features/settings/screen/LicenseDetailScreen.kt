package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.LicenseDetailViewModel

/** Connects [LicenseDetailContent] to its ViewModel. */
@Composable
fun LicenseDetailScreen(
    onBack: () -> Unit,
    showBack: Boolean = true,
    viewModel: LicenseDetailViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    LicenseDetailContent(ui, onBack = onBack, showBack = showBack)
}
