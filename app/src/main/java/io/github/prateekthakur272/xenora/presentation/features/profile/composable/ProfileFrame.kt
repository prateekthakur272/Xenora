package io.github.prateekthakur272.xenora.presentation.features.profile.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.DockedTopBar
import io.github.prateekthakur272.xenora.presentation.common.PageSurface

/**
 * Clean full-width profile scaffold matching Xenora's minimalist Settings layout:
 * docked top bar over the app background and a centered column up to 600dp wide.
 */
@Composable
internal fun ProfileFrame(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize()) {
            DockedTopBar(title, onBack = onBack, actions = actions)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 600.dp).fillMaxSize().verticalScroll(rememberScrollState()),
                    content = content,
                )
            }
        }
    }
}
