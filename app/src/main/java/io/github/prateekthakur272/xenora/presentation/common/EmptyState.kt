package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Centered animated illustration, a title and a line of help, and ways to act on it: a main button
 * ([actionLabel] / [onAction], with an optional [actionIcon]), a quieter second button, and tappable [suggestions]
 * (for example greetings to send). The text and buttons ease in when the state appears.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmptyState(
    illustration: Illustration,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    suggestions: List<String> = emptyList(),
    onSuggestion: (String) -> Unit = {},
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        IllustrationImage(illustration)
        AnimatedVisibility(shown, enter = fadeIn(tween(350, 120)) + slideInVertically(tween(350, 120)) { it / 3 }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                if (subtitle != null) {
                    Text(subtitle, Modifier.widthIn(max = 300.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                if (suggestions.isNotEmpty()) {
                    FlowRow(
                        Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        suggestions.forEach { s -> AssistChip(onClick = { onSuggestion(s) }, label = { Text(s) }) }
                    }
                }
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(12.dp))
                    // A dark pill, the strongest thing on the page, as in the reference.
                    Button(
                        onClick = onAction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface),
                        contentPadding = PaddingValues(horizontal = 36.dp),
                        modifier = Modifier.height(52.dp).widthIn(min = 160.dp),
                    ) {
                        if (actionIcon != null) { Icon(actionIcon, null, Modifier.size(18.dp)); Spacer(Modifier.size(8.dp)) }
                        Text(actionLabel, style = MaterialTheme.typography.titleSmall)
                    }
                }
                if (secondaryLabel != null && onSecondary != null) {
                    Button(
                        onClick = onSecondary, shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface),
                        contentPadding = PaddingValues(horizontal = 36.dp),
                        modifier = Modifier.height(52.dp).widthIn(min = 160.dp),
                    ) { Text(secondaryLabel, style = MaterialTheme.typography.titleSmall) }
                }
            }
        }
    }
}
