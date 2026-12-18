package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.HorizontalDivider
import io.github.prateekthakur272.xenora.presentation.common.greyPageColor
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.OutgoingAttachment
import io.github.prateekthakur272.xenora.presentation.common.PickPhoneContact
import io.github.prateekthakur272.xenora.presentation.common.currentLocation
import io.github.prateekthakur272.xenora.presentation.common.importAudio
import io.github.prateekthakur272.xenora.presentation.common.importFile
import io.github.prateekthakur272.xenora.presentation.common.importVideo
import io.github.prateekthakur272.xenora.presentation.common.readContact
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.greyPageCardColor
import io.github.prateekthakur272.xenora.presentation.common.importImage
import io.github.prateekthakur272.xenora.presentation.features.chat.util.previewOf
import kotlinx.coroutines.launch

/**
 * The docked message bar: a round attach button, a borderless rounded field, and a send button that appears once there is text. Replying
 * or editing shows a banner on top of the field. Enter sends and Shift+Enter adds a line on a hardware keyboard.
 */
@Composable
internal fun MessageComposer(
    modifier: Modifier = Modifier,
    contentMaxWidth: androidx.compose.ui.unit.Dp,
    replyingTo: Message?,
    editing: Message?,
    onCancel: () -> Unit,
    onTyping: () -> Unit,
    onSend: (String) -> Unit,
    onPhoto: (path: String, width: Int, height: Int, caption: String) -> Unit,
    onPhotoFailed: () -> Unit,
    onAttach: (OutgoingAttachment, caption: String) -> Unit,
    onAttachFailed: (String) -> Unit,
) {
    val editText = (editing?.content as? MessageContent.Text)?.text.orEmpty()
    var text by remember(editing?.id) { mutableStateOf(editText) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sheetOpen by remember { mutableStateOf(false) }
    // File-based kinds carry the typed text as their caption; location and contact have no caption.
    fun attach(a: OutgoingAttachment?, failure: String) {
        if (a == null) { onAttachFailed(failure); return }
        val captioned = a !is OutgoingAttachment.Location && a !is OutgoingAttachment.Contact
        onAttach(a, if (captioned) text else "")
        if (captioned) text = ""
    }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            if (context.contentResolver.getType(uri)?.startsWith("video/") == true) attach(importVideo(context, uri), "Couldn't read that video")
            else {
                val img = importImage(context, uri)
                if (img == null) onPhotoFailed() else { onPhoto(img.path, img.width, img.height, text); text = "" }
            }
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { attach(importFile(context, uri), "Couldn't read that file") }
    }
    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { attach(importAudio(context, uri), "Couldn't read that audio file") }
    }
    val contactPicker = rememberLauncherForActivityResult(PickPhoneContact()) { uri ->
        if (uri != null) scope.launch { attach(readContact(context, uri), "Couldn't read that contact") }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) scope.launch { attach(currentLocation(context), "Couldn't get your location. Is location turned on?") }
        else onAttachFailed("Location permission is needed to share where you are")
    }
    fun pick(option: AttachmentOption) {
        sheetOpen = false
        when (option) {
            AttachmentOption.Gallery -> mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            AttachmentOption.File -> filePicker.launch(arrayOf("*/*"))
            AttachmentOption.Music -> musicPicker.launch(arrayOf("audio/*"))
            AttachmentOption.Contact -> contactPicker.launch(Unit)
            AttachmentOption.Location -> locationPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }
    fun submit() { if (text.isNotBlank()) { onSend(text); text = "" } }

    val banner = when {
        editing != null -> "Editing message" to editText
        replyingTo != null -> (replyingTo.senderName ?: "Reply") to previewOf(replyingTo)
        else -> null
    }

    // Docked to the bottom edge: a full-width bar with a hairline on top, holding the field and the send button.
    if (sheetOpen) AttachmentSheet(onPick = ::pick, onDismiss = { sheetOpen = false })
    Surface(modifier.fillMaxWidth(), color = greyPageCardColor()) {
        Column(Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            // The bar spans the full width; its contents keep to the same column as the messages.
            Column(Modifier.widthIn(max = contentMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally)) {
            AnimatedVisibility(banner != null) {
                if (banner != null) ComposerBanner(banner.first, banner.second, editing != null, onCancel)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Attach sits on the left, outside the field; hidden while editing text.
                if (editing == null) {
                    Surface(
                        onClick = { sheetOpen = true },
                        modifier = Modifier.size(44.dp), shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) { Box(contentAlignment = Alignment.Center) { Icon(AppIcons.Add, "Attach") } }
                }
                Surface(Modifier.weight(1f), shape = RoundedCornerShape(22.dp), color = greyPageColor()) {
                    // A compact field (44dp for one line) instead of the taller stock text field.
                    Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) {
                            Text("Message", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it; if (it.isNotEmpty()) onTyping() },
                            modifier = Modifier.fillMaxWidth().onPreviewKeyEvent { e ->
                                if (e.type == KeyEventType.KeyDown && e.key == Key.Enter && !e.isShiftPressed) { submit(); true } else false
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 6,
                        )
                    }
                }
                // Send appears only when there is something to send, so the field gets the room otherwise.
                AnimatedVisibility(text.isNotBlank(), enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                    SendButton(editing = editing != null, onClick = ::submit)
                }
            }
            }
        }
    }
}

@Composable
private fun ComposerBanner(title: String, subtitle: String, editing: Boolean, onCancel: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (editing) AppIcons.Edit else AppIcons.Reply, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        Row(
            Modifier.weight(1f).padding(start = 12.dp).height(IntrinsicSize.Min)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
        ) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)))
            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onCancel) { Icon(AppIcons.Close, "Cancel", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun SendButton(editing: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = CircleShape, modifier = Modifier.size(44.dp),
        color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
            Icon(if (editing) AppIcons.Check else AppIcons.Send, if (editing) "Save" else "Send")
        }
    }
}
