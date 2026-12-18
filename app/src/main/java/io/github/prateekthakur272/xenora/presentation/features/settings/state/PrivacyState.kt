package io.github.prateekthakur272.xenora.presentation.features.settings.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.BlockedSender
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleKind
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleSummary
import io.github.prateekthakur272.xenora.domain.model.PrivacySettingKey
import io.github.prateekthakur272.xenora.domain.model.SecuritySummary

data class PrivacyUiState(
    val rules: Map<PrivacySettingKey, PrivacyRuleSummary> = emptyMap(),
    val security: SecuritySummary = SecuritySummary(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: String? = null,
    val editingRule: PrivacySettingKey? = null,
    val showSessions: Boolean = false,
    val showBlocked: Boolean = false,
    val showAccountTtl: Boolean = false,
)

@Stable
class PrivacyActions(
    val onBack: () -> Unit = {},
    val onEditRule: (PrivacySettingKey) -> Unit = {},
    val onDismissRule: () -> Unit = {},
    val onSelectAudience: (PrivacySettingKey, PrivacyRuleKind) -> Unit = { _, _ -> },
    val onToggleReadDate: (Boolean) -> Unit = {},
    val onOpenSessions: () -> Unit = {},
    val onDismissSessions: () -> Unit = {},
    val onTerminateSession: (Long) -> Unit = {},
    val onTerminateAllOtherSessions: () -> Unit = {},
    val onOpenBlocked: () -> Unit = {},
    val onDismissBlocked: () -> Unit = {},
    val onUnblock: (BlockedSender) -> Unit = {},
    val onOpenAccountTtl: () -> Unit = {},
    val onDismissAccountTtl: () -> Unit = {},
    val onSelectAccountTtl: (Int) -> Unit = {},
    val onDismissError: () -> Unit = {},
)
