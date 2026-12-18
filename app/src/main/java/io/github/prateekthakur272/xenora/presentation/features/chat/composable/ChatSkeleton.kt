package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.rememberShimmerBrush

/** Shimmering placeholder bubbles shown while the first page of messages loads. */
@Composable
internal fun ChatSkeleton(modifier: Modifier = Modifier) {
    val incomingBrush = rememberShimmerBrush()
    val outgoingBrush = rememberShimmerBrush(
        baseColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
        highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
    )
    // Bottom first, like the real list: (outgoing?, width, height)
    val rows = listOf(
        Triple(true, 150.dp, 38.dp),
        Triple(false, 230.dp, 56.dp),
        Triple(false, 120.dp, 38.dp),
        Triple(true, 210.dp, 38.dp),
        Triple(true, 260.dp, 74.dp),
        Triple(false, 180.dp, 38.dp),
    )
    Column(
        modifier = modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
    ) {
        rows.reversed().forEach { (out, w, h) ->
            SkeletonBubble(out, w, h, if (out) outgoingBrush else incomingBrush)
        }
    }
}

@Composable
private fun SkeletonBubble(outgoing: Boolean, width: Dp, height: Dp, brush: Brush) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start) {
        Box(Modifier.width(width).height(height).clip(RoundedCornerShape(18.dp)).background(brush))
    }
}
