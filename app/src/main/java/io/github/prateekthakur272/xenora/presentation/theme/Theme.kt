package io.github.prateekthakur272.xenora.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.rememberCustomTabUriHandler

private val LightColorScheme = lightColorScheme(
    primary = Palette.Blue40, onPrimary = Palette.Neutral99,
    primaryContainer = Palette.Blue90, onPrimaryContainer = Palette.Blue10,
    secondary = Palette.NeutralVar30, onSecondary = Palette.Neutral99,
    secondaryContainer = Palette.NeutralVar90, onSecondaryContainer = Palette.Neutral10,
    tertiary = Palette.Teal40, onTertiary = Palette.Neutral99,
    tertiaryContainer = Palette.Teal90, onTertiaryContainer = Palette.Neutral10,
    background = Palette.Neutral99, onBackground = Palette.Neutral10,
    surface = Palette.Neutral99, onSurface = Palette.Neutral10,
    surfaceVariant = Palette.NeutralVar90, onSurfaceVariant = Palette.NeutralVar30,
    surfaceContainerLowest = Palette.Neutral99, surfaceContainerLow = Palette.Neutral95,
    surfaceContainer = Palette.Neutral95, surfaceContainerHigh = Palette.Neutral92,
    surfaceContainerHighest = Palette.Neutral90,
    outline = Palette.NeutralVar50, outlineVariant = Palette.DividerLight, // outlineVariant is the colour of every divider
    error = Palette.Red40, onError = Palette.Neutral99,
    errorContainer = Palette.Red90, onErrorContainer = Palette.Red10,
)

private val DarkColorScheme = darkColorScheme(
    primary = Palette.Blue80, onPrimary = Palette.Blue10,
    primaryContainer = Palette.Blue30, onPrimaryContainer = Palette.Blue90,
    secondary = Palette.NeutralVar80, onSecondary = Palette.Neutral10,
    secondaryContainer = Palette.NeutralVar30, onSecondaryContainer = Palette.NeutralVar90,
    tertiary = Palette.Teal80, onTertiary = Palette.Neutral10,
    tertiaryContainer = Palette.Teal40, onTertiaryContainer = Palette.Teal90,
    background = Palette.Neutral10, onBackground = Palette.Neutral92,
    surface = Palette.Neutral10, onSurface = Palette.Neutral92,
    surfaceVariant = Palette.NeutralVar30, onSurfaceVariant = Palette.NeutralVar80,
    surfaceContainerLowest = Palette.Neutral10, surfaceContainerLow = Palette.Neutral12,
    surfaceContainer = Palette.Neutral12, surfaceContainerHigh = Palette.Neutral17,
    surfaceContainerHighest = Palette.Neutral22,
    outline = Palette.NeutralVar60, outlineVariant = Palette.NeutralVar30,
    error = Palette.Red80, onError = Palette.Red10,
    errorContainer = Palette.Red30, onErrorContainer = Palette.Red90,
)

/** One set of corner radii for the whole app; use `MaterialTheme.shapes.*` instead of literals. */
private val XenoraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun XenoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(colorScheme = colorScheme, typography = Typography, shapes = XenoraShapes) {
        CompositionLocalProvider(LocalUriHandler provides rememberCustomTabUriHandler(), content = content)
    }
}
