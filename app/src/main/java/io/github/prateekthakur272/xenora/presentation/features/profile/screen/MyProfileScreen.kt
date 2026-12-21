package io.github.prateekthakur272.xenora.presentation.features.profile.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileActions
import io.github.prateekthakur272.xenora.presentation.features.profile.viewmodel.MyProfileViewModel
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.ProfileSettingsList

/** Connects [MyProfileContent] to its ViewModel. */
@Composable
fun MyProfileScreen(
    onOpenAccount: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLicenses: () -> Unit,
    viewModel: MyProfileViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpenAccount) {
        MyProfileActions(
            onEdit = viewModel::startEdit,
            onEditInfo = onOpenAccount,
            onSetPhoto = viewModel::setProfilePhoto,
            onRemovePhoto = viewModel::removeProfilePhoto,
            onPhotoFailed = viewModel::photoFailed,
            onDismissEdit = viewModel::dismissEdit,
            onSave = viewModel::save,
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
    MyProfileContent(ui, actions) {
        ProfileSettingsList(onOpenAccount, onOpenAppearance, onOpenPrivacy, onOpenNotifications, onOpenLicenses)
    }
}
