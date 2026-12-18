package io.github.prateekthakur272.xenora.presentation.features.profile.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileActions
import io.github.prateekthakur272.xenora.presentation.features.profile.viewmodel.MyProfileViewModel

/** Connects [MyProfileContent] to its ViewModel. */
@Composable
fun MyProfileScreen(
    onOpenSettings: () -> Unit,
    onEditInfo: () -> Unit = onOpenSettings,
    viewModel: MyProfileViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpenSettings, onEditInfo) {
        MyProfileActions(
            onEdit = viewModel::startEdit,
            onEditInfo = onEditInfo,
            onOpenSettings = onOpenSettings,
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
    MyProfileContent(ui, actions)
}
