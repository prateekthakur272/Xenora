package io.github.prateekthakur272.xenora.presentation.features.profile.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ChatHistoryConfirmDialog
import io.github.prateekthakur272.xenora.presentation.features.profile.state.ProfileConfirm
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsConfirmDialog

/** The confirmation for whichever destructive action is pending, if any. */
@Composable
internal fun ProfileConfirmDialog(
    confirm: ProfileConfirm?,
    name: String,
    canDeleteForEveryone: Boolean = false,
    onConfirmBlock: () -> Unit,
    onConfirmDeleteContact: () -> Unit,
    onConfirmDeleteChat: (forEveryone: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    when (confirm) {
        null -> Unit
        ProfileConfirm.Block -> SettingsConfirmDialog(
            title = "Block $name?",
            message = "They won't be able to message or call you. You can unblock them any time.",
            confirmLabel = "Block",
            onConfirm = onConfirmBlock,
            onDismiss = onDismiss,
            icon = AppIcons.Block,
        )
        ProfileConfirm.Unblock -> SettingsConfirmDialog(
            title = "Unblock $name?",
            message = "They will be able to message and call you again.",
            confirmLabel = "Unblock",
            onConfirm = onConfirmBlock,
            onDismiss = onDismiss,
            icon = AppIcons.Block,
            destructive = false,
        )
        ProfileConfirm.DeleteContact -> SettingsConfirmDialog(
            title = "Delete contact?",
            message = "$name will be removed from your contacts. Your chat with them stays.",
            confirmLabel = "Delete",
            onConfirm = onConfirmDeleteContact,
            onDismiss = onDismiss,
            icon = AppIcons.Delete,
        )
        ProfileConfirm.DeleteChat -> ChatHistoryConfirmDialog(
            title = "Delete chat with $name?",
            message = "This chat and its history will be removed from your chat list.",
            confirmLabel = "Delete chat",
            canDeleteForEveryone = canDeleteForEveryone,
            revokeLabel = "Also delete for $name",
            onConfirm = onConfirmDeleteChat,
            onDismiss = onDismiss,
        )
    }
}

/** Telegram's report questionnaire: pick a reason (possibly several levels deep), then optionally explain. */
@Composable
internal fun ReportDialog(
    step: ReportStep,
    onChoose: (ByteArray) -> Unit,
    onSubmitText: (optionId: ByteArray, text: String) -> Unit,
    onDismiss: () -> Unit,
) {
    when (step) {
        is ReportStep.Choose -> AlertDialog(
            onDismissRequest = onDismiss,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(step.title.ifBlank { "Report" }) },
            text = {
                Column {
                    step.options.forEach { option ->
                        Text(
                            option.text,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onChoose(option.id) }
                                .padding(vertical = 14.dp),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        )
        is ReportStep.Describe -> {
            var text by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Add details") },
                text = {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text(if (step.optional) "Optional" else "Describe the problem") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { onSubmitText(step.optionId, text) },
                        enabled = step.optional || text.isNotBlank(),
                    ) { Text("Send report") }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
            )
        }
        else -> Unit
    }
}
