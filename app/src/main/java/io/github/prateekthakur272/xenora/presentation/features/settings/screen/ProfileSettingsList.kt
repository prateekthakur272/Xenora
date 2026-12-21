package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsActions
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.SettingsViewModel

/** The settings rows, for placing under the profile details on the Profile tab. */
@Composable
fun ColumnScope.ProfileSettingsList(
    onOpenAccount: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLicenses: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(onOpenAccount, onOpenAppearance, onOpenPrivacy, onOpenNotifications, onOpenLicenses) {
        SettingsActions(
            onOpenAccount = onOpenAccount,
            onOpenAppearance = onOpenAppearance,
            onOpenPrivacy = onOpenPrivacy,
            onOpenNotifications = onOpenNotifications,
            onOpenLicenses = onOpenLicenses,
        )
    }
    val themeLabel = when (ui.settings.themeMode) {
        ThemeMode.System -> "System"
        ThemeMode.Light -> "Light"
        ThemeMode.Dark -> "Dark"
    }
    SettingsRows(themeLabel, selectedSection = null, actions = actions)
}
