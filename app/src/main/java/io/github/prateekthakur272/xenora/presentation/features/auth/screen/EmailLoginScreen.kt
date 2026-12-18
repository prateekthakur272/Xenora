package io.github.prateekthakur272.xenora.presentation.features.auth.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.KeyboardType
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.GoogleSignInButton
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.SingleFieldForm

@Composable
internal fun EmailLoginScreen(
    busy: Boolean,
    error: String?,
    onSubmit: (String) -> Unit,
    allowGoogle: Boolean = false,
    onGoogleToken: (String) -> Unit = {},
    onGoogleFailure: (String) -> Unit = {},
) {
    SingleFieldForm(
        Illustration.Email, "Your email", "Telegram needs an email address to protect this login.",
        "Email address", KeyboardType.Email, busy, error, "Continue", onSubmit,
        extra = { if (allowGoogle) GoogleSignInButton(busy, onGoogleToken, onGoogleFailure) },
    )
}
