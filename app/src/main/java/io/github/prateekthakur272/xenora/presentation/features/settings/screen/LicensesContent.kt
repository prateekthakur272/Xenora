package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.OpenSourceLibrary
import io.github.prateekthakur272.xenora.presentation.common.DockedTopBar
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.ListSkeleton
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.SearchPill
import io.github.prateekthakur272.xenora.presentation.features.settings.state.LicensesActions
import io.github.prateekthakur272.xenora.presentation.features.settings.state.LicensesUiState
import io.github.prateekthakur272.xenora.presentation.navigation.LocalNavBarInset

/** Searchable list of third-party open-source libraries used in Xenora, styled after Google apps. */
@Composable
fun LicensesContent(
    ui: LicensesUiState,
    actions: LicensesActions,
    selectedLibraryId: String? = null,
    modifier: Modifier = Modifier,
) {
    val bottomInset = maxOf(
        LocalNavBarInset.current,
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
    )

    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize()) {
            DockedTopBar("Open source licenses", onBack = actions.onBack)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    ui.loading -> ListSkeleton(avatarSize = null)
                    else -> Column(Modifier.fillMaxSize()) {
                        SearchPill(
                            query = ui.query,
                            onChange = actions.onQueryChange,
                            placeholder = "Search libraries",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        if (ui.libraries.isEmpty()) {
                            EmptyState(
                                illustration = Illustration.NoResults,
                                title = "No libraries found",
                                subtitle = if (ui.query.isNotBlank()) "Nothing matches \"${ui.query.trim()}\"." else "No open-source license notices were found.",
                                actionLabel = if (ui.query.isNotBlank()) "Clear search" else null,
                                onAction = if (ui.query.isNotBlank()) ({ actions.onQueryChange("") }) else null,
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(top = 4.dp, bottom = bottomInset + 8.dp),
                            ) {
                                item(key = "count") {
                                    Text(
                                        text = "${ui.libraries.size} ${if (ui.libraries.size == 1) "library" else "libraries"}",
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                items(ui.libraries, key = { it.id }) { lib ->
                                    LibraryRow(
                                        library = lib,
                                        selected = lib.id == selectedLibraryId,
                                        onClick = { actions.onOpenLibrary(lib.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(
    library: OpenSourceLibrary,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val licenseSummary = library.licenses.joinToString(", ") { it.spdxId ?: it.name }.takeIf { it.isNotBlank() }
    val subtitle = listOfNotNull(licenseSummary, library.version).joinToString(" · ")

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (selected) colors.primaryContainer.copy(alpha = 0.7f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            library.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotEmpty()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
