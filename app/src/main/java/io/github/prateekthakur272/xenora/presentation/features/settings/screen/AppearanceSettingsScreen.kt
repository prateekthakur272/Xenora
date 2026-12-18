package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.DockedTopBar
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsActionRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionLabel
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.settingsBottomInset
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsUiState
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.SettingsViewModel

/** Appearance settings: minimalist theme selection. */
@Composable
fun AppearanceSettingsScreen(
    onBack: () -> Unit,
    showBack: Boolean = true,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    AppearanceSettingsContent(ui, onThemeMode = viewModel::setThemeMode, onBack = onBack, showBack = showBack)
}

@Composable
fun AppearanceSettingsContent(
    ui: SettingsUiState,
    onThemeMode: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    showBack: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val bottomInset = settingsBottomInset(isDetailPane = !showBack)
    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize()) {
            DockedTopBar("Appearance", onBack = onBack.takeIf { showBack })
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 8.dp),
            ) {
                SettingsSectionLabel("Theme")
                ThemeMode.entries.forEach { mode ->
                    val (label, icon) = when (mode) {
                        ThemeMode.System -> "System default" to AppIcons.Contrast
                        ThemeMode.Light -> "Light" to AppIcons.Sun
                        ThemeMode.Dark -> "Dark" to AppIcons.Moon
                    }
                    val selected = ui.settings.themeMode == mode
                    SettingsActionRow(
                        title = label,
                        icon = icon,
                        onClick = { onThemeMode(mode) },
                        trailing = { RadioButton(selected = selected, onClick = null) },
                    )
                }
                Spacer(Modifier.height(bottomInset + 16.dp))
            }
        }
    }
}
