package io.github.prateekthakur272.xenora.presentation.features.settings.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.ProfileEdit
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.model.UsernameAvailability
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader

/** Minimalist bottom sheet offering gallery selection and optional removal for the profile photo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountPhotoSheet(
    hasPhoto: Boolean,
    onChooseFromGallery: () -> Unit,
    onRemovePhoto: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            SettingsSheetHeader(
                title = "Profile photo",
                icon = AppIcons.Camera,
                subtitle = if (hasPhoto) "Update or remove your profile picture" else "Add a profile picture",
            )
            SettingsActionRow(
                title = "Choose from gallery",
                icon = AppIcons.Image,
                onClick = onChooseFromGallery,
            )
            if (hasPhoto) {
                SettingsActionRow(
                    title = "Remove current photo",
                    icon = AppIcons.Delete,
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = onRemovePhoto,
                )
            }
        }
    }
}

/** Focused sheet for editing first and last name. */
@Composable
internal fun EditNameSheet(
    profile: UserProfile,
    saving: Boolean,
    serverError: String?,
    onSave: (firstName: String, lastName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var first by remember(profile.firstName) { mutableStateOf(profile.firstName) }
    var last by remember(profile.lastName) { mutableStateOf(profile.lastName) }
    val localError = ProfileEdit.validateName(first, last)
    val dirty = first != profile.firstName || last != profile.lastName

    AccountEditorSheet(
        title = "Name",
        subtitle = "Shown on your profile and in chats",
        icon = AppIcons.Contacts,
        saving = saving,
        saveEnabled = localError == null,
        error = serverError ?: if (dirty) localError else null,
        onSave = { onSave(first, last) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = first,
            onValueChange = { if (it.length <= ProfileEdit.MAX_NAME) first = it },
            label = { Text("First name") },
            singleLine = true,
            enabled = !saving,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = last,
            onValueChange = { if (it.length <= ProfileEdit.MAX_NAME) last = it },
            label = { Text("Last name (optional)") },
            singleLine = true,
            enabled = !saving,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Focused sheet for editing, copying, or clearing the public @username with live availability checks. */
@Composable
internal fun EditUsernameSheet(
    profile: UserProfile,
    availability: UsernameAvailability,
    saving: Boolean,
    serverError: String?,
    onCheckUsername: (String) -> Unit,
    onCopyLink: (String) -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var username by remember(profile.username) { mutableStateOf(profile.username.orEmpty()) }
    val localError = ProfileEdit.validateUsername(username)
    val isCurrent = username.equals(profile.username.orEmpty(), ignoreCase = true)
    val canSave = localError == null &&
        availability !is UsernameAvailability.Checking &&
        (availability !is UsernameAvailability.Unavailable || isCurrent)

    val (helperText, helperColor) = when {
        serverError != null -> null to MaterialTheme.colorScheme.onSurfaceVariant
        availability is UsernameAvailability.Checking -> "Checking availability…" to MaterialTheme.colorScheme.onSurfaceVariant
        availability is UsernameAvailability.Available -> "@$username is available" to MaterialTheme.colorScheme.primary
        availability is UsernameAvailability.Current && username.isNotEmpty() ->
            "This is your current username" to MaterialTheme.colorScheme.onSurfaceVariant
        availability is UsernameAvailability.Unavailable -> availability.reason to MaterialTheme.colorScheme.error
        username.isEmpty() -> "Leave blank to remove your username" to MaterialTheme.colorScheme.onSurfaceVariant
        else -> "People can find you via t.me/$username" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    AccountEditorSheet(
        title = "Username",
        subtitle = "Anyone can find you with this link or @handle",
        icon = AppIcons.Link,
        saving = saving,
        saveEnabled = canSave,
        error = serverError,
        secondaryAction = {
            if (!profile.username.isNullOrEmpty()) {
                TextButton(
                    onClick = { onSave("") },
                    enabled = !saving,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Remove")
                }
            }
        },
        onSave = { onSave(username) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = username,
            onValueChange = { raw ->
                val cleaned = raw.replace(" ", "").removePrefix("@")
                username = cleaned
                onCheckUsername(cleaned)
            },
            label = { Text("Username") },
            prefix = { Text("@") },
            singleLine = true,
            enabled = !saving,
            isError = localError != null || availability is UsernameAvailability.Unavailable,
            supportingText = helperText?.let { text ->
                { Text(text, color = helperColor) }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        if (username.isNotBlank() && localError == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                TextButton(
                    onClick = { onCopyLink("https://t.me/$username") },
                    enabled = !saving,
                ) {
                    Text("Copy t.me/$username")
                }
            }
        }
    }
}

/** Focused sheet for editing or clearing the profile bio with a character counter. */
@Composable
internal fun EditBioSheet(
    profile: UserProfile,
    saving: Boolean,
    serverError: String?,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var bio by remember(profile.bio) { mutableStateOf(profile.bio.orEmpty()) }
    val localError = ProfileEdit.validateBio(bio)
    val overLimit = bio.length > ProfileEdit.MAX_BIO

    AccountEditorSheet(
        title = "Bio",
        subtitle = "A few words about yourself",
        icon = AppIcons.Info,
        saving = saving,
        saveEnabled = localError == null,
        error = serverError ?: localError,
        secondaryAction = {
            if (!profile.bio.isNullOrEmpty()) {
                TextButton(
                    onClick = { onSave("") },
                    enabled = !saving,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Clear bio")
                }
            }
        },
        onSave = { onSave(bio) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it },
            label = { Text("Bio") },
            minLines = 3,
            maxLines = 5,
            enabled = !saving,
            isError = overLimit,
            supportingText = {
                Text(
                    "${bio.length} / ${ProfileEdit.MAX_BIO}",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    color = if (overLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Minimalist sheet displaying the registered phone number with a quick copy action. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountPhoneSheet(
    phone: String?,
    onCopyPhone: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsSheetHeader(
                title = "Phone number",
                icon = AppIcons.Phone,
                subtitle = "Used to sign in to your Telegram account",
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = phone ?: "No phone number visible",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    if (!phone.isNullOrBlank()) {
                        OutlinedButton(onClick = {
                            onCopyPhone(phone)
                            onDismiss()
                        }) {
                            Text("Copy number")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountEditorSheet(
    title: String,
    subtitle: String,
    icon: ImageVector,
    saving: Boolean,
    saveEnabled: Boolean,
    error: String?,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    secondaryAction: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
            SettingsSheetHeader(title = title, icon = icon, subtitle = subtitle)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (secondaryAction != null) secondaryAction()
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss, enabled = !saving) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onSave,
                        enabled = saveEnabled && !saving,
                    ) {
                        if (saving) {
                            AppLoader(
                                size = 16.dp,
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}
