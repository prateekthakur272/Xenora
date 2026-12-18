package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sleek breathing-arc spinner on a soft circular track, replacing stock Material spinners across
 * buttons, inline search bars, media downloads, and cold start screens.
 */
@Composable
internal fun AppLoader(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 2.8.dp,
    progress: (() -> Float)? = null,
) {
    if (progress != null) {
        val fraction = progress().coerceIn(0f, 1f)
        Canvas(modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = color.copy(alpha = 0.16f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                style = stroke,
            )
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "app-loader")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),
        label = "rotation",
    )
    val sweep by transition.animateFloat(
        initialValue = 28f,
        targetValue = 240f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 1250, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sweep",
    )
    val lagAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2200, easing = LinearEasing)),
        label = "lag",
    )

    Canvas(modifier.size(size)) {
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = color.copy(alpha = 0.14f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke,
        )
        drawArc(
            color = color,
            startAngle = rotation + lagAngle * 0.25f - 90f,
            sweepAngle = sweep,
            useCenter = false,
            style = stroke,
        )
    }
}

/** Sleek sliding capsule progress bar for search queries and top-bar network waits. */
@Composable
internal fun AppLinearLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "app-linear-loader")
    val progress by transition.animateFloat(
        initialValue = -0.38f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1150, easing = FastOutSlowInEasing)),
        label = "offset",
    )
    Canvas(modifier.fillMaxWidth().height(3.dp)) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = color.copy(alpha = 0.14f), cornerRadius = radius)
        val barWidth = size.width * 0.38f
        val left = (progress * size.width).coerceAtLeast(0f)
        val right = ((progress * size.width) + barWidth).coerceAtMost(size.width)
        val visibleWidth = right - left
        if (visibleWidth > 0f) {
            drawRoundRect(
                color = color,
                topLeft = Offset(left, 0f),
                size = Size(visibleWidth, size.height),
                cornerRadius = radius,
            )
        }
    }
}

/** Shared horizontal diagonal shimmer gradient used across all skeleton placeholders. */
@Composable
internal fun rememberShimmerBrush(
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    highlightColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1250, easing = LinearEasing)),
        label = "shimmer-x",
    )
    return Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(translate, 0f),
        end = Offset(translate + 420f, 180f),
    )
}

/** Shimmering placeholder list for chats, contacts, or open-source libraries. */
@Composable
internal fun ListSkeleton(
    modifier: Modifier = Modifier,
    count: Int = 8,
    avatarSize: Dp? = 54.dp,
    showTimestamp: Boolean = false,
) {
    val brush = rememberShimmerBrush()
    val titleFractions = listOf(0.56f, 0.44f, 0.64f, 0.48f, 0.52f, 0.60f, 0.46f, 0.54f)
    val subFractions = listOf(0.76f, 0.62f, 0.84f, 0.58f, 0.72f, 0.66f, 0.80f, 0.52f)
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        repeat(count) { i ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (avatarSize != null) {
                    Box(Modifier.size(avatarSize).clip(CircleShape).background(brush))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(titleFractions[i % titleFractions.size])
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush),
                        )
                        if (showTimestamp) {
                            Spacer(Modifier.width(16.dp))
                            Box(
                                Modifier
                                    .width(36.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(brush),
                            )
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth(subFractions[i % subFractions.size])
                            .height(11.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush),
                    )
                }
            }
        }
    }
}

/** Shimmering placeholder for own profile and user profiles. */
@Composable
internal fun ProfileSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(92.dp).clip(CircleShape).background(brush))
        Spacer(Modifier.height(14.dp))
        Box(Modifier.width(156.dp).height(20.dp).clip(RoundedCornerShape(7.dp)).background(brush))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.width(96.dp).height(12.dp).clip(RoundedCornerShape(5.dp)).background(brush))
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp)).background(brush))
            Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp)).background(brush))
        }
        Spacer(Modifier.height(28.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            repeat(3) { idx ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(brush))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth(if (idx == 0) 0.45f else if (idx == 1) 0.36f else 0.72f)
                                .height(13.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(brush),
                        )
                        Box(Modifier.width(68.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(brush))
                    }
                }
            }
        }
    }
}

/** Shimmering placeholder for inner Settings detail screens. */
@Composable
internal fun SettingsSkeleton(modifier: Modifier = Modifier, rows: Int = 6) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(Modifier.width(88.dp).height(12.dp).clip(RoundedCornerShape(5.dp)).background(brush))
        repeat(rows) { i ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(brush))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth(if (i % 2 == 0) 0.48f else 0.62f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush),
                    )
                    if (i % 2 == 1) {
                        Box(Modifier.fillMaxWidth(0.35f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(brush))
                    }
                }
                Box(Modifier.width(42.dp).height(12.dp).clip(RoundedCornerShape(5.dp)).background(brush))
            }
        }
    }
}
