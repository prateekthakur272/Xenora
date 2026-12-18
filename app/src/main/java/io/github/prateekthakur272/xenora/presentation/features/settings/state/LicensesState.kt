package io.github.prateekthakur272.xenora.presentation.features.settings.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.OpenSourceLibrary

/** What the Open Source Licenses list shows. */
data class LicensesUiState(
    val libraries: List<OpenSourceLibrary> = emptyList(),
    val totalCount: Int = 0,
    val query: String = "",
    val loading: Boolean = true,
)

@Stable
class LicensesActions(
    val onBack: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onOpenLibrary: (String) -> Unit = {},
)

/** What a single library's license notice screen shows. */
data class LicenseDetailUiState(
    val library: OpenSourceLibrary? = null,
    val loading: Boolean = true,
)
