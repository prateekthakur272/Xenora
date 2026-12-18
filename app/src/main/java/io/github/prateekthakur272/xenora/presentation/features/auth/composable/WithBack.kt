package io.github.prateekthakur272.xenora.presentation.features.auth.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLinearLoader

/** Wraps a login screen with a back arrow in the top-start corner and a progress bar while [busy]. */
@Composable
internal fun WithBack(onBack: () -> Unit, busy: Boolean = false, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
        content()
        if (busy) AppLinearLoader(Modifier.fillMaxWidth().align(Alignment.TopCenter))
        IconButton(onClick = onBack, enabled = !busy, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
            Icon(AppIcons.Back, contentDescription = "Back")
        }
    }
}
