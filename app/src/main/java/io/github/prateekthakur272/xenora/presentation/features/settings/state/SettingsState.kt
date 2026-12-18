package io.github.prateekthakur272.xenora.presentation.features.settings.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.AppSettings

/** Top-level sections inside the Settings hub. */
enum class SettingsSection { Account, Appearance, Privacy, Notifications }

/** Target for quick search inside Settings. */
enum class SettingsSearchTarget { Account, Appearance, Privacy, Notifications, Licenses }

/** A searchable entry inside the Settings hub. */
data class SettingsSearchItem(
    val title: String,
    val sectionLabel: String,
    val target: SettingsSearchTarget,
    val keywords: List<String> = emptyList(),
)

/** What the settings hub shows: app settings and live search filter. */
data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val query: String = "",
    val searchResults: List<SettingsSearchItem> = emptyList(),
)

@Stable
class SettingsActions(
    val onOpenAccount: () -> Unit = {},
    val onOpenAppearance: () -> Unit = {},
    val onOpenPrivacy: () -> Unit = {},
    val onOpenNotifications: () -> Unit = {},
    val onOpenLicenses: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
)
