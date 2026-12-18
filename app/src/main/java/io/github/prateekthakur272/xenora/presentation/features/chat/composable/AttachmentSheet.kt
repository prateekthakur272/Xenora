package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.ActionTile
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSheetHeader

internal enum class AttachmentOption(val label: String) { Gallery("Gallery"), File("File"), Music("Music"), Location("Location"), Contact("Contact") }

private val AttachmentOption.icon: ImageVector
    @Composable get() = when (this) {
        AttachmentOption.Gallery -> AppIcons.Image
        AttachmentOption.File -> AppIcons.File
        AttachmentOption.Music -> AppIcons.Mic
        AttachmentOption.Location -> AppIcons.Location
        AttachmentOption.Contact -> AppIcons.Contacts
    }

/** What can be attached, as a grid of tiles in the same style as the profile actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AttachmentSheet(onPick: (AttachmentOption) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSheetHeader(title = "Attach", icon = AppIcons.Attach, subtitle = "Send something to this chat")
            AttachmentOption.entries.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { option -> ActionTile(option.icon, option.label, { onPick(option) }, Modifier.weight(1f)) }
                    // Keep a short last row aligned to the same column width.
                    repeat(3 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
