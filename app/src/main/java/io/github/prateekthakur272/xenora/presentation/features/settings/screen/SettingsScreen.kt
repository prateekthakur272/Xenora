package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsActions
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsSection
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.SettingsViewModel

/** Connects [SettingsContent] to its ViewModel. */
@Composable
fun SettingsScreen(
    onOpenAccount: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenLicenses: () -> Unit = {},
    selectedSection: SettingsSection? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpenAccount, onOpenAppearance, onOpenPrivacy, onOpenNotifications, onOpenLicenses) {
        SettingsActions(
            onOpenAccount = onOpenAccount,
            onOpenAppearance = onOpenAppearance,
            onOpenPrivacy = onOpenPrivacy,
            onOpenNotifications = onOpenNotifications,
            onOpenLicenses = onOpenLicenses,
            onQueryChange = viewModel::setQuery,
        )
    }
    SettingsContent(ui, actions, selectedSection = selectedSection)
}
