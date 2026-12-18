package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.height
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.SecretChatDetails
import io.github.prateekthakur272.xenora.domain.model.SecretChatStage
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.greyPageCardColor
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.DialogChoice
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsChoiceDialog
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsConfirmDialog
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSheetHeader

private val KeyPalette = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFD5E6F3),
    Color(0xFF2D5775),
    Color(0xFF2F99C9),
)

private val AutoDeleteOptions = listOf(
    DialogChoice(0, "Off", "Keep messages until deleted manually"),
    DialogChoice(5, "5 seconds"),
    DialogChoice(15, "15 seconds"),
    DialogChoice(30, "30 seconds"),
    DialogChoice(60, "1 minute"),
    DialogChoice(300, "5 minutes"),
    DialogChoice(3600, "1 hour"),
    DialogChoice(86_400, "1 day"),
    DialogChoice(604_800, "1 week"),
)

private val StandardAutoDeleteOptions = listOf(
    DialogChoice(0, "Off", "Keep messages until deleted manually"),
    DialogChoice(86_400, "1 day"),
    DialogChoice(604_800, "1 week"),
    DialogChoice(2_592_000, "1 month"),
)

/**
 * Encryption key verification sheet showing TDLib's 12x12 visual key grid, copyable 32-byte hex
 * fingerprint, protocol metadata, and persistent local verification toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SecretChatKeyDialog(
    chatTitle: String,
    details: SecretChatDetails,
    isVerified: Boolean = false,
    isKeyChanged: Boolean = false,
    onCopyFingerprint: (String) -> Unit = {},
    onVerify: () -> Unit = {},
    onRevokeVerification: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val indices = details.keyColorIndices()
    val fingerprint = details.keyHexFingerprint()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsSheetHeader(
                title = "Encryption key",
                icon = if (isVerified) AppIcons.CheckCircle else AppIcons.Lock,
                iconTint = when {
                    isKeyChanged -> MaterialTheme.colorScheme.error
                    isVerified -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
                subtitle = "End-to-end encrypted with $chatTitle",
            )

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (isKeyChanged || isVerified) {
                    val container = if (isKeyChanged) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    }
                    val content = if (isKeyChanged) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = container,
                        contentColor = content,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                if (isKeyChanged) AppIcons.Info else AppIcons.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isKeyChanged) {
                                    "This encryption key changed since your last verification. Compare again with $chatTitle."
                                } else {
                                    "Verified on this device"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                if (indices.size >= 144) {
                    SecretKeyGridPreview(
                        indices = indices,
                        modifier = Modifier.size(148.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                }

                if (fingerprint.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = fingerprint,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(onClick = { onCopyFingerprint(fingerprint) }) {
                                Icon(
                                    AppIcons.Copy,
                                    contentDescription = "Copy fingerprint",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Compare this image and fingerprint side-by-side with $chatTitle's device. If they match, no third party can intercept your messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = buildString {
                        append("Secret chat #${details.secretChatId}")
                        if (details.layer > 0) append(" · Layer ${details.layer}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isVerified) {
                        TextButton(
                            onClick = onRevokeVerification,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) {
                            Text("Unverify")
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = onDismiss) { Text("Done") }
                    } else {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text("Close") }
                        if (fingerprint.isNotEmpty()) {
                            Button(onClick = {
                                onVerify()
                                onDismiss()
                            }) {
                                Text(if (isKeyChanged) "Verify new key" else "Verify key")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AutoDeleteTimerDialog(
    selectedSeconds: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    isSecretChat: Boolean = true,
) {
    val options = if (isSecretChat) AutoDeleteOptions else StandardAutoDeleteOptions
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            SettingsSheetHeader(
                title = if (isSecretChat) "Self-destruct timer" else "Auto-delete messages",
                subtitle = if (isSecretChat) {
                    "Messages vanish after they have been read"
                } else {
                    "New messages in this chat vanish automatically after this time"
                },
                icon = AppIcons.Clock,
            )
            Spacer(Modifier.height(8.dp))
            options.forEachIndexed { index, option ->
                if (index > 0) {
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
                val isSelected = option.value == selectedSeconds
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { onSelect(option.value) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = isSelected, onClick = { onSelect(option.value) })
                    Column(Modifier.weight(1f)) {
                        Text(
                            option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        )
                        option.description?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun CloseSecretChatDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsConfirmDialog(
        title = "Close secret chat?",
        message = "Closing this secret chat deletes its encryption keys. Messages remain on this device, and no new messages can be sent.",
        confirmLabel = "Close chat",
        icon = AppIcons.Lock,
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** Minimalist confirmation dialog for clearing chat history or deleting/leaving a chat. */
@Composable
internal fun ChatHistoryConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    canDeleteForEveryone: Boolean,
    revokeLabel: String,
    onConfirm: (forEveryone: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var revokeForEveryone by remember(title, canDeleteForEveryone) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (canDeleteForEveryone) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .toggleable(
                                value = revokeForEveryone,
                                onValueChange = { revokeForEveryone = it },
                                role = Role.Checkbox,
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Checkbox(checked = revokeForEveryone, onCheckedChange = null)
                        Text(
                            revokeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(canDeleteForEveryone && revokeForEveryone) }) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

/** Reusable 12x12 pixel visualization of a Secret Chat encryption key hash. */
@Composable
internal fun SecretKeyGridPreview(
    indices: List<Int>,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    Surface(
        modifier = modifier,
        shape = shape,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (indices.size < 144) return@Canvas
            val cellW = size.width / 12f
            val cellH = size.height / 12f
            for (row in 0 until 12) {
                for (col in 0 until 12) {
                    val idx = indices[row * 12 + col].coerceIn(0, 3)
                    drawRect(
                        color = KeyPalette[idx],
                        topLeft = Offset(col * cellW, row * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f),
                    )
                }
            }
        }
    }
}

/** Docked footer shown in place of the composer when a secret chat is pending key exchange or closed. */
@Composable
internal fun SecretChatStatusBar(
    chatTitle: String,
    stage: SecretChatStage,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxWidth(), color = greyPageCardColor()) {
        Column(Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Icon(
                    AppIcons.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = when (stage) {
                        SecretChatStage.Pending -> "Waiting for $chatTitle to come online…"
                        SecretChatStage.Closed -> "This secret chat was closed"
                        SecretChatStage.Ready -> ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
