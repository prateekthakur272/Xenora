package io.github.prateekthakur272.xenora.presentation.premium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** Provided once at the root from the account's real Premium status. */
val LocalIsPremium = compositionLocalOf { false }

/**
 * Premium-only UI. Non-premium accounts see nothing at all: no lock icons, no upsell dialogs.
 * Wrap every premium feature's entry point in this.
 */
@Composable
fun PremiumGate(content: @Composable () -> Unit) {
    if (LocalIsPremium.current) content()
}
