package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment

@Composable
internal fun DeleteMessageDialog(
    count: Int,
    canDeleteForEveryone: Boolean,
    canDeleteForMe: Boolean,
    onDismiss: () -> Unit,
    onDelete: (forEveryone: Boolean) -> Unit,
) {
    val plural = count > 1
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(if (plural) "Delete $count messages?" else "Delete message?") },
        text = {
            Text(
                when {
                    canDeleteForEveryone && plural -> "You can delete them for everyone or only remove them from your side."
                    canDeleteForEveryone -> "You can delete it for everyone or only remove it from your side."
                    plural -> "They will be removed from your side only."
                    else -> "It will be removed from your side only."
                },
            )
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (canDeleteForEveryone) {
                    TextButton(onClick = { onDelete(true) }) {
                        Text("Delete for everyone", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (canDeleteForMe || !canDeleteForEveryone) {
                    TextButton(onClick = { onDelete(false) }) {
                        Text(if (canDeleteForEveryone) "Delete for me" else "Delete")
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
