package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The app's small round mark, shown beside the title: a paper plane on the brand colour. */
@Composable
fun XenoraMark(modifier: Modifier = Modifier, size: Dp = 36.dp) {
    Surface(modifier.size(size), shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
        Box(contentAlignment = Alignment.Center) {
            Icon(AppIcons.Send, null, Modifier.size(size * 0.5f), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}
