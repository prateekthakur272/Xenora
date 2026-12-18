package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Colours for pages made of cards on a tinted background (profiles, settings). In light theme the page is a light
 * grey and the cards are near-white; in dark theme the page is the darkest surface and the cards are lifted from it.
 */
@Composable
fun greyPageColor(): Color = MaterialTheme.colorScheme.run { if (background.luminance() > 0.5f) surfaceContainerHigh else background }

@Composable
fun greyPageCardColor(): Color = MaterialTheme.colorScheme.run { if (background.luminance() > 0.5f) surface else surfaceContainerHigh }
