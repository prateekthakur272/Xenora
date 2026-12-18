package io.github.prateekthakur272.xenora.presentation.features.auth.screen

import androidx.compose.runtime.Composable
import io.github.prateekthakur272.xenora.domain.model.AuthStep
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.PrimaryButton
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout

/** Dead-end login states: Telegram wants a purchase, the login failed, or the user is signed out. */
@Composable
internal fun LoginStatusScreen(step: AuthStep, onRestart: () -> Unit) {
    when (step) {
        is AuthStep.PremiumRequired -> LoginScreenLayout(
            Illustration.Error, "Can't sign in here",
            "Telegram requires a paid purchase for this login. Contact ${step.supportEmail} for help.",
        ) { PrimaryButton("Back", false, onRestart) }
        is AuthStep.Failed -> LoginScreenLayout(Illustration.Error, "Something went wrong", step.message) {
            PrimaryButton("Try again", false, onRestart)
        }
        else -> LoginScreenLayout(Illustration.Welcome, "You're signed out", "Sign in again to continue.") {
            PrimaryButton("Sign in", false, onRestart)
        }
    }
}
