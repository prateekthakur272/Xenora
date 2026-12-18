package io.github.prateekthakur272.xenora.presentation.features.auth.state

import io.github.prateekthakur272.xenora.domain.model.AuthStep

data class AuthUiState(val step: AuthStep = AuthStep.Loading, val busy: Boolean = false, val error: String? = null)
