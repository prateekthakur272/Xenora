package io.github.prateekthakur272.xenora.presentation.features.profile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.di.ApplicationScope
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.ProfileEdit
import io.github.prateekthakur272.xenora.domain.model.UsernameAvailability
import io.github.prateekthakur272.xenora.domain.usecase.CheckUsernameAvailability
import io.github.prateekthakur272.xenora.domain.usecase.LogOut
import io.github.prateekthakur272.xenora.domain.usecase.ObserveMyProfile
import io.github.prateekthakur272.xenora.domain.usecase.RemoveMyProfilePhoto
import io.github.prateekthakur272.xenora.domain.usecase.SetMyProfilePhoto
import io.github.prateekthakur272.xenora.domain.usecase.UpdateMyBio
import io.github.prateekthakur272.xenora.domain.usecase.UpdateMyName
import io.github.prateekthakur272.xenora.domain.usecase.UpdateMyProfile
import io.github.prateekthakur272.xenora.domain.usecase.UpdateMyUsername
import io.github.prateekthakur272.xenora.presentation.features.profile.state.AccountEditField
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MyProfileViewModel @Inject constructor(
    observeMe: ObserveMyProfile,
    private val updateProfile: UpdateMyProfile,
    private val updateName: UpdateMyName,
    private val updateBio: UpdateMyBio,
    private val updateUsername: UpdateMyUsername,
    private val checkUsernameAvailability: CheckUsernameAvailability,
    private val logOut: LogOut,
    private val setPhoto: SetMyProfilePhoto,
    private val removePhotoUseCase: RemoveMyProfilePhoto,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {
    private data class Local(
        val editing: Boolean = false,
        val activeField: AccountEditField? = null,
        val saving: Boolean = false,
        val error: String? = null,
        val confirmLogout: Boolean = false,
        val uploadingPhoto: Boolean = false,
        val usernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    )
    private val local = MutableStateFlow(Local())
    private var usernameCheckJob: Job? = null

    val state: StateFlow<MyProfileUiState> = combine(observeMe(), local) { me, l ->
        MyProfileUiState(
            profile = me,
            loading = me == null,
            editing = l.editing,
            activeField = l.activeField,
            saving = l.saving,
            error = l.error,
            confirmLogout = l.confirmLogout,
            uploadingPhoto = l.uploadingPhoto,
            usernameAvailability = l.usernameAvailability,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyProfileUiState())

    fun startEdit() = local.update { it.copy(editing = true, error = null) }
    fun dismissEdit() = local.update { if (it.saving) it else it.copy(editing = false, error = null) }

    fun openField(field: AccountEditField) {
        usernameCheckJob?.cancel()
        val initialAvailability = if (field == AccountEditField.Username && !state.value.profile?.username.isNullOrEmpty()) {
            UsernameAvailability.Current
        } else {
            UsernameAvailability.Idle
        }
        local.update { it.copy(activeField = field, error = null, usernameAvailability = initialAvailability) }
    }

    fun dismissField() {
        if (local.value.saving) return
        usernameCheckJob?.cancel()
        local.update { it.copy(activeField = null, error = null, usernameAvailability = UsernameAvailability.Idle) }
    }

    fun dismissError() = local.update { it.copy(error = null) }
    fun setProfilePhoto(path: String) {
        if (local.value.uploadingPhoto) return
        local.update { it.copy(uploadingPhoto = true, activeField = null, error = null) }
        viewModelScope.launch {
            val error = try { setPhoto(path); null } catch (e: AppException) { e.message ?: "Couldn't set your photo" }
            local.update { it.copy(uploadingPhoto = false, error = error) }
        }
    }

    fun removeProfilePhoto() {
        if (local.value.uploadingPhoto) return
        local.update { it.copy(uploadingPhoto = true, activeField = null, error = null) }
        viewModelScope.launch {
            val error = try { removePhotoUseCase(); null } catch (e: AppException) { e.message ?: "Couldn't remove your photo" }
            local.update { it.copy(uploadingPhoto = false, error = error) }
        }
    }

    fun photoFailed() = local.update { it.copy(error = "Couldn't read that image") }

    fun askLogout() = local.update { it.copy(confirmLogout = true) }
    fun dismissLogout() = local.update { it.copy(confirmLogout = false) }

    fun save(edit: ProfileEdit) {
        val me = state.value.profile ?: return
        runSave("Couldn't save your profile") { updateProfile(me, edit) }
    }

    fun saveName(firstName: String, lastName: String) {
        val me = state.value.profile ?: return
        runSave("Couldn't update your name") { updateName(me, firstName, lastName) }
    }

    fun saveBio(bio: String) {
        val me = state.value.profile ?: return
        runSave("Couldn't update your bio") { updateBio(me, bio) }
    }

    fun saveUsername(username: String) {
        val me = state.value.profile ?: return
        runSave("Couldn't update your username") { updateUsername(me, username) }
    }

    fun checkUsername(raw: String) {
        usernameCheckJob?.cancel()
        val cleaned = raw.trim().removePrefix("@")
        if (cleaned.isEmpty()) {
            local.update { it.copy(usernameAvailability = UsernameAvailability.Idle) }
            return
        }
        val current = state.value.profile?.username
        if (cleaned.equals(current, ignoreCase = true)) {
            local.update { it.copy(usernameAvailability = UsernameAvailability.Current) }
            return
        }
        ProfileEdit.validateUsername(cleaned)?.let { reason ->
            local.update { it.copy(usernameAvailability = UsernameAvailability.Unavailable(reason)) }
            return
        }
        local.update { it.copy(usernameAvailability = UsernameAvailability.Checking) }
        usernameCheckJob = viewModelScope.launch {
            delay(350)
            val result = checkUsernameAvailability(cleaned)
            local.update { it.copy(usernameAvailability = result) }
        }
    }

    private fun runSave(fallbackError: String, block: suspend () -> Unit) {
        if (local.value.saving) return
        local.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val error = try { block(); null } catch (e: AppException) { e.message ?: fallbackError }
            // Keep the active form/sheet open when a request fails so nothing typed is lost.
            local.update {
                it.copy(
                    saving = false,
                    error = error,
                    editing = if (it.editing) error != null else false,
                    activeField = if (error == null) null else it.activeField,
                )
            }
        }
    }

    /** Signing out replaces this whole screen, so run it on the app scope rather than this ViewModel's. */
    fun confirmLogout() {
        local.update { it.copy(confirmLogout = false) }
        appScope.launch { try { logOut() } catch (_: AppException) { } }
    }
}
