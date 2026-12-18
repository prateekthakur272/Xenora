package io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.BlockedSender
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleKind
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleSummary
import io.github.prateekthakur272.xenora.domain.model.PrivacySettingKey
import io.github.prateekthakur272.xenora.domain.model.SecuritySummary
import io.github.prateekthakur272.xenora.domain.repository.PrivacySecurityRepository
import io.github.prateekthakur272.xenora.presentation.features.settings.state.PrivacyUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PrivacyViewModel @Inject constructor(
    private val repo: PrivacySecurityRepository,
) : ViewModel() {
    private data class Local(
        val security: SecuritySummary = SecuritySummary(),
        val rulesLoaded: Boolean = false,
        val securityLoaded: Boolean = false,
        val busy: Boolean = false,
        val error: String? = null,
        val editingRule: PrivacySettingKey? = null,
        val showSessions: Boolean = false,
        val showBlocked: Boolean = false,
        val showAccountTtl: Boolean = false,
    )

    private val local = MutableStateFlow(Local())
    private val rulesFlow = MutableStateFlow<Map<PrivacySettingKey, PrivacyRuleSummary>>(emptyMap())

    val state: StateFlow<PrivacyUiState> = combine(rulesFlow, local) { rules, l ->
        PrivacyUiState(
            rules = rules,
            security = l.security,
            loading = !l.rulesLoaded && !l.securityLoaded,
            busy = l.busy,
            error = l.error,
            editingRule = l.editingRule,
            showSessions = l.showSessions,
            showBlocked = l.showBlocked,
            showAccountTtl = l.showAccountTtl,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrivacyUiState())

    init {
        viewModelScope.launch {
            repo.observePrivacyRules().collect { rules ->
                rulesFlow.value = rules
                local.update { it.copy(rulesLoaded = true) }
            }
        }
        refreshSecurity()
    }

    fun editRule(key: PrivacySettingKey) = local.update { it.copy(editingRule = key) }
    fun dismissRule() = local.update { it.copy(editingRule = null) }
    fun openSessions() = local.update { it.copy(showSessions = true) }
    fun dismissSessions() = local.update { it.copy(showSessions = false) }
    fun openBlocked() = local.update { it.copy(showBlocked = true) }
    fun dismissBlocked() = local.update { it.copy(showBlocked = false) }
    fun openAccountTtl() = local.update { it.copy(showAccountTtl = true) }
    fun dismissAccountTtl() = local.update { it.copy(showAccountTtl = false) }
    fun dismissError() = local.update { it.copy(error = null) }

    fun setAudience(key: PrivacySettingKey, audience: PrivacyRuleKind) {
        local.update { it.copy(editingRule = null) }
        runMutation {
            repo.setPrivacyRule(key, audience)
            rulesFlow.update { current ->
                val prev = current[key]
                current + (key to PrivacyRuleSummary(audience, prev?.allowExceptions ?: 0, prev?.restrictExceptions ?: 0))
            }
        }
    }

    fun setShowReadDate(show: Boolean) {
        val previous = local.value.security.showReadDate
        local.update { it.copy(security = it.security.copy(showReadDate = show)) }
        runMutation(onError = {
            local.update { it.copy(security = it.security.copy(showReadDate = previous)) }
        }) {
            repo.setShowReadDate(show)
        }
    }

    fun setAccountTtl(days: Int) {
        local.update { it.copy(showAccountTtl = false) }
        runMutation {
            repo.setAccountTtlDays(days)
            local.update { it.copy(security = it.security.copy(accountTtlDays = days)) }
        }
    }

    fun terminateSession(sessionId: Long) = runMutation {
        repo.terminateSession(sessionId)
        refreshSecurity()
    }

    fun terminateAllOtherSessions() = runMutation {
        repo.terminateAllOtherSessions()
        refreshSecurity()
    }

    fun unblock(sender: BlockedSender) = runMutation {
        repo.unblockSender(sender)
        refreshSecurity()
    }

    private fun refreshSecurity() {
        viewModelScope.launch {
            val summary = runCatching { repo.loadSecuritySummary() }.getOrNull()
            local.update {
                if (summary != null) it.copy(security = summary, securityLoaded = true)
                else it.copy(securityLoaded = true)
            }
        }
    }

    private fun runMutation(onError: () -> Unit = {}, block: suspend () -> Unit) {
        viewModelScope.launch {
            local.update { it.copy(busy = true, error = null) }
            try {
                block()
                local.update { it.copy(busy = false) }
            } catch (e: AppException) {
                onError()
                local.update { it.copy(busy = false, error = e.message ?: "Couldn't update privacy setting") }
            }
        }
    }
}
