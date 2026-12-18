package io.github.prateekthakur272.xenora.presentation.features.profile.composable

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsActionRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionLabel

/** One full-width detail line on a profile; tapping copies [value] when [copyable] is true. */
internal class ProfileInfo(
    val value: String,
    val label: String,
    val icon: ImageVector? = null,
    val copyable: Boolean = true,
)

/** Minimalist full-width details section using monochrome rows and copy-to-clipboard on tap. */
@Composable
internal fun ProfileInfoCard(
    items: List<ProfileInfo>,
    modifier: Modifier = Modifier,
    sectionTitle: String? = "Details",
) {
    if (items.isEmpty()) return
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    Column(modifier.fillMaxWidth().padding(top = 4.dp)) {
        if (sectionTitle != null) SettingsSectionLabel(sectionTitle)
        items.forEach { item ->
            SettingsActionRow(
                title = item.value,
                subtitle = item.label,
                icon = item.icon,
                onClick = if (item.copyable) {
                    {
                        clipboard.setText(AnnotatedString(item.value))
                        Toast.makeText(context, "${item.label} copied", Toast.LENGTH_SHORT).show()
                    }
                } else null,
                trailing = if (item.copyable) {
                    {
                        Icon(
                            AppIcons.Copy,
                            contentDescription = "Copy ${item.label}",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else null,
            )
        }
    }
}
