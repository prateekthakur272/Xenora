package io.github.prateekthakur272.xenora.presentation.features.auth.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.KeyboardType
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.GoogleSignInButton
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.SingleFieldForm

@Composable
internal fun EmailCodeScreen(
    busy: Boolean,
    error: String?,
    onSubmit: (String) -> Unit,
    allowGoogle: Boolean = false,
    onGoogleToken: (String) -> Unit = {},
    onGoogleFailure: (String) -> Unit = {},
) {
    SingleFieldForm(
        Illustration.EnterCode, "Check your email", "Enter the code we sent to your email address.",
        "Code", KeyboardType.Number, busy, error, "Continue", onSubmit,
        extra = { if (allowGoogle) GoogleSignInButton(busy, onGoogleToken, onGoogleFailure) },
    )
}
