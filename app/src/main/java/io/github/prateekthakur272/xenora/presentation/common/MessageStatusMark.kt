package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus

/** Flat delivery mark: clock while sending, one tick sent, two ticks read, dot-in-circle failed. */
@Composable
internal fun MessageStatusMark(status: DeliveryStatus, color: Color, errorColor: Color, size: Dp = 16.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 16f
        val stroke = Stroke(width = 1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (status) {
            DeliveryStatus.Sending -> {
                drawCircle(color, radius = 5.5f * u, center = center, style = stroke)
                drawLine(color, center, Offset(center.x, center.y - 3f * u), 1.6f * u, StrokeCap.Round)
                drawLine(color, center, Offset(center.x + 2.4f * u, center.y + 1f * u), 1.6f * u, StrokeCap.Round)
            }
            DeliveryStatus.Sent -> tick(color, stroke, u, dx = 2.5f)
            DeliveryStatus.Read -> { tick(color, stroke, u, dx = 0f); tick(color, stroke, u, dx = 4.5f) }
            DeliveryStatus.Failed -> {
                drawCircle(errorColor, radius = 6.5f * u, center = center)
                drawLine(Color.White, Offset(center.x, center.y - 3f * u), Offset(center.x, center.y + 0.6f * u), 1.7f * u, StrokeCap.Round)
                drawCircle(Color.White, radius = 1f * u, center = Offset(center.x, center.y + 3.2f * u))
            }
        }
    }
}

private fun DrawScope.tick(color: Color, stroke: Stroke, u: Float, dx: Float) {
    val p = Path().apply {
        moveTo((1.5f + dx) * u, 8.4f * u)
        lineTo((4.6f + dx) * u, 11.4f * u)
        lineTo((10f + dx) * u, 4.6f * u)
    }
    drawPath(p, color, style = stroke)
}
