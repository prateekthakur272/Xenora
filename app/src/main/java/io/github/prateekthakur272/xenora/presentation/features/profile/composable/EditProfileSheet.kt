package io.github.prateekthakur272.xenora.presentation.features.profile.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.ProfileEdit
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader

/** Edit name, bio and username. Stays open with the error shown when Telegram rejects something (e.g. a taken username). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditProfileSheet(
    profile: UserProfile,
    saving: Boolean,
    error: String?,
    onSave: (ProfileEdit) -> Unit,
    onDismiss: () -> Unit,
) {
    var first by remember { mutableStateOf(profile.firstName) }
    var last by remember { mutableStateOf(profile.lastName) }
    var bio by remember { mutableStateOf(profile.bio.orEmpty()) }
    var username by remember { mutableStateOf(profile.username.orEmpty()) }
    val edit = ProfileEdit(first, last, bio, username.removePrefix("@"))
    val problem = edit.validate()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Edit, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurface)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Edit profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Update your name, bio, and Telegram username",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                first, { first = it }, Modifier.fillMaxWidth(), label = { Text("First name") }, singleLine = true, enabled = !saving,
                shape = MaterialTheme.shapes.medium, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                last, { last = it }, Modifier.fillMaxWidth(), label = { Text("Last name (optional)") }, singleLine = true, enabled = !saving,
                shape = MaterialTheme.shapes.medium, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                bio, { bio = it.take(ProfileEdit.MAX_BIO) }, Modifier.fillMaxWidth(), label = { Text("Bio") }, enabled = !saving, maxLines = 3,
                shape = MaterialTheme.shapes.medium,
                supportingText = { Text("${bio.length}/${ProfileEdit.MAX_BIO}") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                username, { username = it.trim().removePrefix("@") }, Modifier.fillMaxWidth(), label = { Text("Username") }, prefix = { Text("@") },
                singleLine = true, enabled = !saving, shape = MaterialTheme.shapes.medium,
                supportingText = { Text("People can find you as @username. Leave empty to remove it.") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
            )
            val message = error ?: problem.takeIf { first.isNotBlank() || username.isNotEmpty() || bio.isNotEmpty() }
            if (message != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        message,
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Button(
                onClick = { onSave(edit) },
                enabled = !saving && problem == null,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (saving) AppLoader(size = 20.dp, strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary) else Text("Save")
            }
            TextButton(onClick = onDismiss, enabled = !saving, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cancel") }
            Spacer(Modifier.height(8.dp))
        }
    }
}
