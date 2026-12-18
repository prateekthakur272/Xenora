package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * A full-screen page with its own background colour. Unlike a bare `background` modifier it also sets the default
 * text and icon colour to match, so text stays readable in dark mode.
 */
@Composable
fun PageSurface(color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier.fillMaxSize(), color = color, contentColor = MaterialTheme.colorScheme.onBackground, content = content)
}
