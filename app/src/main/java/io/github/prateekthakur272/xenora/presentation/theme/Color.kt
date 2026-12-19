package io.github.prateekthakur272.xenora.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Xenora's brand palette. Every colour in the app should come from [MaterialTheme.colorScheme]
 * (built from these in Theme.kt), never from a literal in a screen.
 */
internal object Palette {
    // Brand blue
    val Blue10 = Color(0xFF001B3E)
    val Blue30 = Color(0xFF00458F)
    val Blue40 = Color(0xFF1F6FEB)
    val Blue80 = Color(0xFFA9C7FF)
    val Blue90 = Color(0xFFD6E3FF)
    // Teal accent
    val Teal40 = Color(0xFF00796B)
    val Teal80 = Color(0xFF6FD7C6)
    val Teal90 = Color(0xFFB2F0E6)
    // Cool neutrals (no hue that could read as a tint)
    val Neutral99 = Color(0xFFFAFBFD)
    val Neutral95 = Color(0xFFF1F3F7)
    val Neutral92 = Color(0xFFEBEEF3)
    val Neutral90 = Color(0xFFE3E6EC)
    /** Hairlines and dividers in light theme: a light grey that separates without drawing the eye. */
    val DividerLight = Color(0xFFE4E7EC)
    val Neutral10 = Color(0xFF14171C)
    val Neutral12 = Color(0xFF1A1D23)
    val Neutral17 = Color(0xFF22262D)
    val Neutral22 = Color(0xFF2B2F37)
    val NeutralVar30 = Color(0xFF424852)
    val NeutralVar50 = Color(0xFF727884)
    val NeutralVar60 = Color(0xFF8C919D)
    val NeutralVar80 = Color(0xFFC2C7D2)
    val NeutralVar90 = Color(0xFFDEE3EE)
    // Status
    val Red40 = Color(0xFFBA1A1A)
    val Red80 = Color(0xFFFFB4AB)
    val Red90 = Color(0xFFFFDAD6)
    val Red10 = Color(0xFF410002)
    val Red30 = Color(0xFF93000A)
    // Secret chat emerald accent (Telegram-style green for light & dark surfaces)
    val SecretGreenLight = Color(0xFF1E9E49)
    val SecretGreenDark = Color(0xFF55D16B)
}

@Composable
fun secretChatAccentColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() > 0.5f) Palette.SecretGreenLight else Palette.SecretGreenDark

/** QR codes must stay dark-on-light in both themes or scanners fail. */
val QrInk = Color(0xFF111111)
val QrPaper = Color(0xFFFFFFFF)
