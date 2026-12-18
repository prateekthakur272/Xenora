package io.github.prateekthakur272.xenora.presentation.features.settings.screen

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import io.github.prateekthakur272.xenora.presentation.common.DockedTopBar
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.SettingsSkeleton
import io.github.prateekthakur272.xenora.presentation.common.importImage
import io.github.prateekthakur272.xenora.presentation.features.profile.state.AccountEditField
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileActions
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileUiState
import io.github.prateekthakur272.xenora.presentation.features.profile.viewmodel.MyProfileViewModel
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.AccountPhoneSheet
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.AccountPhotoSheet
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.EditBioSheet
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.EditNameSheet
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.EditUsernameSheet
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsActionRow
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsChevron
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsConfirmDialog
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsErrorBanner
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionDivider
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionLabel
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.settingsBottomInset
import io.github.prateekthakur272.xenora.presentation.media.Avatar
import kotlinx.coroutines.launch

/** Account settings: photo options, focused per-field profile editing, contact info, and session controls. */
@Composable
fun AccountSettingsScreen(
    onBack: () -> Unit,
    showBack: Boolean = true,
    viewModel: MyProfileViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel) {
        MyProfileActions(
            onSetPhoto = viewModel::setProfilePhoto,
            onRemovePhoto = viewModel::removeProfilePhoto,
            onPhotoFailed = viewModel::photoFailed,
            onOpenField = viewModel::openField,
            onDismissField = viewModel::dismissField,
            onSaveName = viewModel::saveName,
            onSaveBio = viewModel::saveBio,
            onSaveUsername = viewModel::saveUsername,
            onCheckUsername = viewModel::checkUsername,
            onAskLogout = viewModel::askLogout,
            onDismissLogout = viewModel::dismissLogout,
            onConfirmLogout = viewModel::confirmLogout,
            onDismissError = viewModel::dismissError,
        )
    }
    AccountSettingsContent(ui, actions, onBack = onBack, showBack = showBack)
}

@Composable
fun AccountSettingsContent(
    ui: MyProfileUiState,
    actions: MyProfileActions,
    onBack: () -> Unit,
    showBack: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val img = importImage(context, uri)
            if (img == null) actions.onPhotoFailed() else actions.onSetPhoto(img.path)
        }
    }
    val launchPicker = {
        if (!ui.uploadingPhoto) {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    val copyWithToast: (String, String) -> Unit = { value, label ->
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }
    val bottomInset = settingsBottomInset(isDetailPane = !showBack)

    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize()) {
            DockedTopBar("Account", onBack = onBack.takeIf { showBack })
            val me = ui.profile
            if (me == null) {
                SettingsSkeleton(modifier = Modifier.weight(1f), rows = 5)
            } else {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !ui.uploadingPhoto) {
                                if (me.avatarFileId != null) {
                                    actions.onOpenField(AccountEditField.Photo)
                                } else {
                                    launchPicker()
                                }
                            }
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Avatar(me.avatarFileId, me.fullName, 84.dp)
                            if (ui.uploadingPhoto) {
                                AppLoader(size = 28.dp, strokeWidth = 2.5.dp)
                            }
                        }
                        Text(
                            text = when {
                                ui.uploadingPhoto -> "Updating photo…"
                                me.avatarFileId != null -> "Edit photo"
                                else -> "Add photo"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    SettingsSectionDivider()
                    SettingsSectionLabel("Profile")
                    SettingsActionRow(
                        title = "Name",
                        subtitle = me.fullName,
                        icon = AppIcons.Contacts,
                        onClick = { actions.onOpenField(AccountEditField.Name) },
                        trailing = { SettingsChevron() },
                    )
                    SettingsActionRow(
                        title = "Username",
                        subtitle = me.username?.let { "@$it" } ?: "Add a username",
                        icon = AppIcons.Link,
                        onClick = { actions.onOpenField(AccountEditField.Username) },
                        trailing = { SettingsChevron() },
                    )
                    SettingsActionRow(
                        title = "Bio",
                        subtitle = me.bio?.takeIf { it.isNotBlank() } ?: "Add a short bio",
                        icon = AppIcons.Info,
                        onClick = { actions.onOpenField(AccountEditField.Bio) },
                        trailing = { SettingsChevron() },
                    )

                    SettingsSectionDivider()
                    SettingsSectionLabel("Contact")
                    SettingsActionRow(
                        title = "Phone number",
                        subtitle = me.phone ?: "Not visible",
                        icon = AppIcons.Phone,
                        onClick = { actions.onOpenField(AccountEditField.Phone) },
                        trailing = { SettingsChevron() },
                    )

                    SettingsSectionDivider()
                    SettingsSectionLabel("Session")
                    SettingsActionRow(
                        title = "Log out",
                        subtitle = "Sign out of this device",
                        icon = AppIcons.LogOut,
                        iconTint = MaterialTheme.colorScheme.error,
                        titleColor = MaterialTheme.colorScheme.error,
                        onClick = actions.onAskLogout,
                    )

                    Spacer(Modifier.height(bottomInset))
                }
            }
            if (ui.error != null && ui.activeField == null) {
                SettingsErrorBanner(ui.error, onDismiss = actions.onDismissError)
            }
        }
    }

    val currentProfile = ui.profile
    if (currentProfile != null) {
        when (ui.activeField) {
            AccountEditField.Photo -> AccountPhotoSheet(
                hasPhoto = currentProfile.avatarFileId != null,
                onChooseFromGallery = {
                    actions.onDismissField()
                    launchPicker()
                },
                onRemovePhoto = actions.onRemovePhoto,
                onDismiss = actions.onDismissField,
            )
            AccountEditField.Name -> EditNameSheet(
                profile = currentProfile,
                saving = ui.saving,
                serverError = ui.error,
                onSave = actions.onSaveName,
                onDismiss = actions.onDismissField,
            )
            AccountEditField.Username -> EditUsernameSheet(
                profile = currentProfile,
                availability = ui.usernameAvailability,
                saving = ui.saving,
                serverError = ui.error,
                onCheckUsername = actions.onCheckUsername,
                onCopyLink = { url -> copyWithToast(url, "Username link") },
                onSave = actions.onSaveUsername,
                onDismiss = actions.onDismissField,
            )
            AccountEditField.Bio -> EditBioSheet(
                profile = currentProfile,
                saving = ui.saving,
                serverError = ui.error,
                onSave = actions.onSaveBio,
                onDismiss = actions.onDismissField,
            )
            AccountEditField.Phone -> AccountPhoneSheet(
                phone = currentProfile.phone,
                onCopyPhone = { number -> copyWithToast(number, "Phone number") },
                onDismiss = actions.onDismissField,
            )
            null -> Unit
        }
    }

    if (ui.confirmLogout) {
        SettingsConfirmDialog(
            title = "Log out?",
            message = "You will need your phone number to sign back in to Telegram.",
            confirmLabel = "Log out",
            icon = AppIcons.LogOut,
            destructive = true,
            onDismiss = actions.onDismissLogout,
            onConfirm = actions.onConfirmLogout,
        )
    }
}
