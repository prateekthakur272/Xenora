package io.github.prateekthakur272.xenora.presentation.features.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.AuthStep
import io.github.prateekthakur272.xenora.domain.usecase.ObserveAuthStep
import io.github.prateekthakur272.xenora.domain.usecase.SignIn
import io.github.prateekthakur272.xenora.presentation.features.auth.state.AuthUiState
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AuthViewModel @Inject constructor(
    observeStep: ObserveAuthStep,
    private val signIn: SignIn,
) : ViewModel() {
    private data class Local(val busy: Boolean = false, val error: String? = null)
    private val local = MutableStateFlow(Local())

    // Telegram briefly reports "loading" (and "signed out" while a login is being cancelled) between real
    // steps. Hold the last real step through those blips so the UI never flashes a spinner or dead end.
    private var lastRealStep: AuthStep = AuthStep.Loading
    // Set while a login is being cancelled; the "signed out" state it passes through is not shown.
    private var cancelling = false

    val state: StateFlow<AuthUiState> = combine(observeStep(), local) { step, l ->
        if (step !is AuthStep.LoggedOut) cancelling = false
        val transient = step is AuthStep.Loading || (step is AuthStep.LoggedOut && (l.busy || cancelling))
        if (!transient) lastRealStep = step
        AuthUiState(if (transient) lastRealStep else step, l.busy, l.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AuthUiState())

    private fun run(block: suspend () -> Unit) {
        if (local.value.busy) return
        local.value = Local(busy = true)
        viewModelScope.launch {
            val error = try { block(); null } catch (e: AppException) { e.message ?: "Something went wrong" }
            local.update { it.copy(busy = false, error = error) }
        }
    }

    fun submitPhone(v: String) = run { signIn.phone(v) }
    fun submitCode(v: String) = run { signIn.code(v) }
    fun submitEmail(v: String) = run { signIn.email(v) }
    fun submitEmailCode(v: String) = run { signIn.emailCode(v) }
    fun submitGoogleToken(v: String) = run { signIn.google(v) }
    fun showError(message: String) = local.update { it.copy(error = message) }
    fun submitPassword(v: String) = run { signIn.password(v) }
    fun register(first: String, last: String) = run { signIn.register(first, last) }
    fun resendCode() = run { signIn.resendCode() }
    fun useQr() = run { signIn.qr() }
    fun restart() = signIn.restart()
    fun cancelLogin() {
        cancelling = true
        run { signIn.cancel() }
    }
}
