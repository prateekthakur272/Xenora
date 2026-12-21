package io.github.prateekthakur272.xenora.presentation.features.profile.screen

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenu
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenuItem
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenuSection
import io.github.prateekthakur272.xenora.presentation.common.ProfileSkeleton
import io.github.prateekthakur272.xenora.presentation.common.importImage
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileActionButton
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileFrame
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileHeader
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileInfo
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileInfoCard
import io.github.prateekthakur272.xenora.presentation.features.profile.state.AccountEditField
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileActions
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileUiState
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.AccountPhotoSheet
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsConfirmDialog
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsErrorBanner
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionDivider
import io.github.prateekthakur272.xenora.presentation.navigation.LocalNavBarInset
import kotlinx.coroutines.launch

/** Clean own profile: basic details, photo update, and Edit info shortcut to Account Settings. */
@Composable
fun MyProfileContent(
    ui: MyProfileUiState,
    actions: MyProfileActions,
    modifier: Modifier = Modifier,
    settings: @Composable ColumnScope.() -> Unit = {},
) {
    var menu by remember { mutableStateOf(false) }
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

    ProfileFrame(
        title = ui.profile?.username?.let { "@$it" } ?: "Profile",
        modifier = modifier,
        actions = {
            Box {
                IconButton(onClick = { menu = true }) { Icon(AppIcons.More, "More") }
                AppPopupMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    AppPopupMenuSection {
                        AppPopupMenuItem(
                            text = if (ui.profile?.avatarFileId != null) "Edit photo" else "Add photo",
                            icon = AppIcons.Camera,
                            onClick = {
                                menu = false
                                if (ui.profile?.avatarFileId != null) actions.onOpenField(AccountEditField.Photo) else launchPicker()
                            },
                        )
                        ui.profile?.username?.let { uname ->
                            AppPopupMenuItem(
                                text = "Copy profile link",
                                icon = AppIcons.Link,
                                onClick = {
                                    menu = false
                                    copyWithToast("https://t.me/$uname", "Profile link")
                                },
                            )
                        }
                    }
                    AppPopupMenuSection {
                        AppPopupMenuItem(
                            text = "Log out",
                            icon = AppIcons.LogOut,
                            destructive = true,
                            onClick = { menu = false; actions.onAskLogout() },
                        )
                    }
                }
            }
        },
    ) {
        val me = ui.profile
        if (me == null) {
            ProfileSkeleton()
        } else {
            ProfileHeader(
                avatarFileId = me.avatarFileId,
                name = me.fullName,
                subtitle = "online",
                subtitleHighlight = true,
                verified = me.isVerified,
                premium = me.isPremium,
                bot = false,
                bio = me.bio,
                uploadingPhoto = ui.uploadingPhoto,
                onAvatarClick = {
                    if (me.avatarFileId != null) actions.onOpenField(AccountEditField.Photo) else launchPicker()
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProfileActionButton(
                    label = "Update photo",
                    icon = AppIcons.Camera,
                    onClick = {
                        if (me.avatarFileId != null) actions.onOpenField(AccountEditField.Photo) else launchPicker()
                    },
                    modifier = Modifier.weight(1f),
                )
                ProfileActionButton(
                    label = "Edit info",
                    icon = AppIcons.Edit,
                    onClick = actions.onEditInfo,
                    modifier = Modifier.weight(1f),
                )
            }

            val details = buildList {
                me.phone?.let { add(ProfileInfo(it, "Mobile", AppIcons.Phone)) }
                me.username?.let { add(ProfileInfo("@$it", "Username", AppIcons.Link)) }
                me.bio?.takeIf { it.isNotBlank() }?.let { add(ProfileInfo(it, "Bio", AppIcons.Info, copyable = false)) }
            }
            if (details.isNotEmpty()) {
                SettingsSectionDivider()
                ProfileInfoCard(details)
            }

            SettingsSectionDivider()
            settings()

            Spacer(Modifier.height(LocalNavBarInset.current + 12.dp))
        }
    }

    ui.error?.takeIf { ui.activeField == null }?.let { err ->
        SettingsErrorBanner(err, onDismiss = actions.onDismissError, bottomPaddingDp = LocalNavBarInset.current.value.toInt())
    }

    val currentProfile = ui.profile
    if (currentProfile != null && ui.activeField == AccountEditField.Photo) {
        AccountPhotoSheet(
            hasPhoto = currentProfile.avatarFileId != null,
            onChooseFromGallery = {
                actions.onDismissField()
                launchPicker()
            },
            onRemovePhoto = actions.onRemovePhoto,
            onDismiss = actions.onDismissField,
        )
    }

    if (ui.confirmLogout) {
        SettingsConfirmDialog(
            title = "Log out?",
            message = "You will need your phone number or QR code to sign back in.",
            confirmLabel = "Log out",
            icon = AppIcons.LogOut,
            destructive = true,
            onDismiss = actions.onDismissLogout,
            onConfirm = actions.onConfirmLogout,
        )
    }
}
