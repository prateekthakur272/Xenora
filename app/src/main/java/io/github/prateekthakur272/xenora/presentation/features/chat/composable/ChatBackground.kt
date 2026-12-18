package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * The conversation backdrop: the theme background with a very faint scatter of flat shapes
 * (circles, rounded squares, plus signs) so large empty areas don't feel dead. Deterministic, no images.
 */
@Composable
internal fun ChatBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val ink = MaterialTheme.colorScheme.primary.copy(alpha = 0.055f)
    val c = MaterialTheme.colorScheme
    // A gentle wash of the brand colours over the plain background, so the conversation isn't a flat sheet.
    val wash = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.tertiaryContainer.copy(alpha = 0.45f), c.primaryContainer.copy(alpha = 0.35f)))
    Box(modifier.fillMaxSize().background(c.background).background(wash)) {
        Canvas(Modifier.fillMaxSize()) {
            val cell = 64.dp.toPx()
            val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            val cols = (size.width / cell).toInt() + 2
            val rows = (size.height / cell).toInt() + 2
            for (r in 0 until rows) for (c in 0 until cols) {
                // Cheap integer hash: stable positions and shapes, no allocation per frame.
                val h = (r * 73856093) xor (c * 19349663)
                val jx = ((h and 0xFF) / 255f - 0.5f) * cell * 0.6f
                val jy = (((h shr 8) and 0xFF) / 255f - 0.5f) * cell * 0.6f
                val o = Offset(c * cell + cell / 2 + jx + (r % 2) * cell / 2, r * cell + cell / 2 + jy)
                val s = 5.dp.toPx() + ((h shr 16) and 0x3) * 1.5.dp.toPx()
                when ((h shr 4) and 0x3) {
                    0 -> drawCircle(ink, s, o, style = stroke)
                    1 -> drawRoundRect(ink, Offset(o.x - s, o.y - s), Size(2 * s, 2 * s), CornerRadius(s / 3), style = stroke)
                    2 -> {
                        drawLine(ink, Offset(o.x - s, o.y), Offset(o.x + s, o.y), stroke.width, StrokeCap.Round)
                        drawLine(ink, Offset(o.x, o.y - s), Offset(o.x, o.y + s), stroke.width, StrokeCap.Round)
                    }
                    else -> drawCircle(ink, s / 3, o)
                }
            }
        }
        content()
    }
}
