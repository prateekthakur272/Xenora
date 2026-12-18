package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Telegram's blue check for official and verified accounts, groups and channels. */
@Composable
internal fun VerifiedBadge(modifier: Modifier = Modifier, size: Dp = 16.dp) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 16f
        drawCircle(color, radius = 8f * u, center = center)
        val check = Path().apply {
            moveTo(4.6f * u, 8.3f * u); lineTo(7f * u, 10.6f * u); lineTo(11.4f * u, 5.6f * u)
        }
        drawPath(check, Color.White, style = Stroke(1.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
