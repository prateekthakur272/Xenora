package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.BuildConfig
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.SearchPill
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsActionRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsChevron
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionDivider
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionLabel
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsActions
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsSearchItem
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsSearchTarget
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsSection
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsUiState
import io.github.prateekthakur272.xenora.presentation.navigation.LocalNavBarInset

/** Simple, Instagram-style Settings hub: search bar and clean monochrome rows grouped by section. */
@Composable
fun SettingsContent(
    ui: SettingsUiState,
    actions: SettingsActions,
    selectedSection: SettingsSection? = null,
    modifier: Modifier = Modifier,
) {
    val themeLabel = when (ui.settings.themeMode) {
        ThemeMode.System -> "System"
        ThemeMode.Light -> "Light"
        ThemeMode.Dark -> "Dark"
    }

    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Text(
                "Settings",
                Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            SearchPill(
                query = ui.query,
                onChange = actions.onQueryChange,
                placeholder = "Search",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )

            if (ui.query.isNotBlank()) {
                SettingsSearchResults(
                    query = ui.query,
                    results = ui.searchResults,
                    onClear = { actions.onQueryChange("") },
                    onSelect = { item ->
                        actions.onQueryChange("")
                        when (item.target) {
                            SettingsSearchTarget.Account -> actions.onOpenAccount()
                            SettingsSearchTarget.Appearance -> actions.onOpenAppearance()
                            SettingsSearchTarget.Privacy -> actions.onOpenPrivacy()
                            SettingsSearchTarget.Notifications -> actions.onOpenNotifications()
                            SettingsSearchTarget.Licenses -> actions.onOpenLicenses()
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            } else {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 6.dp),
                ) {
                    SettingsSectionLabel("Your account")
                    SettingsActionRow(
                        title = "Account",
                        icon = AppIcons.Contacts,
                        selected = selectedSection == SettingsSection.Account,
                        onClick = actions.onOpenAccount,
                        trailing = { SettingsChevron() },
                    )

                    SettingsSectionDivider()
                    SettingsSectionLabel("App & preferences")
                    SettingsActionRow(
                        title = "Appearance",
                        icon = AppIcons.Contrast,
                        trailingValue = themeLabel,
                        selected = selectedSection == SettingsSection.Appearance,
                        onClick = actions.onOpenAppearance,
                        trailing = { SettingsChevron() },
                    )
                    SettingsActionRow(
                        title = "Privacy & Security",
                        icon = AppIcons.Lock,
                        selected = selectedSection == SettingsSection.Privacy,
                        onClick = actions.onOpenPrivacy,
                        trailing = { SettingsChevron() },
                    )
                    SettingsActionRow(
                        title = "Notifications",
                        icon = AppIcons.Bell,
                        selected = selectedSection == SettingsSection.Notifications,
                        onClick = actions.onOpenNotifications,
                        trailing = { SettingsChevron() },
                    )

                    SettingsSectionDivider()
                    SettingsSectionLabel("More info")
                    SettingsActionRow(
                        title = "Open source licenses",
                        icon = AppIcons.File,
                        onClick = actions.onOpenLicenses,
                        trailing = { SettingsChevron() },
                    )
                    SettingsActionRow(
                        title = "About",
                        icon = AppIcons.Info,
                        trailingValue = "v${BuildConfig.VERSION_NAME}",
                    )
                    Spacer(Modifier.height(LocalNavBarInset.current + 12.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSearchResults(
    query: String,
    results: List<SettingsSearchItem>,
    onClear: () -> Unit,
    onSelect: (SettingsSearchItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        if (results.isEmpty()) {
            EmptyState(
                illustration = Illustration.NoResults,
                title = "No settings found",
                subtitle = "Nothing matches \"${query.trim()}\".",
                actionLabel = "Clear search",
                onAction = onClear,
            )
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp)) {
                SettingsSectionLabel("${results.size} ${if (results.size == 1) "match" else "matches"}")
                results.forEach { item ->
                    val icon = when (item.target) {
                        SettingsSearchTarget.Account -> AppIcons.Contacts
                        SettingsSearchTarget.Appearance -> AppIcons.Contrast
                        SettingsSearchTarget.Privacy -> AppIcons.Lock
                        SettingsSearchTarget.Notifications -> AppIcons.Bell
                        SettingsSearchTarget.Licenses -> AppIcons.File
                    }
                    SettingsActionRow(
                        title = item.title,
                        icon = icon,
                        trailingValue = item.sectionLabel,
                        onClick = { onSelect(item) },
                        trailing = { SettingsChevron() },
                    )
                }
                Spacer(Modifier.height(LocalNavBarInset.current + 12.dp))
            }
        }
    }
}
