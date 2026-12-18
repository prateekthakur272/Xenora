package io.github.prateekthakur272.xenora.presentation.features.auth.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.KeyboardType
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.SingleFieldForm

@Composable
internal fun TwoStepPasswordScreen(hint: String, busy: Boolean, error: String?, onSubmit: (String) -> Unit) {
    SingleFieldForm(
        Illustration.Password, "Two-step verification",
        if (hint.isNotEmpty()) "Enter your password. Hint: $hint" else "Enter the password you set for this account.",
        "Password", KeyboardType.Password, busy, error, "Continue", onSubmit, secret = true,
    )
}
