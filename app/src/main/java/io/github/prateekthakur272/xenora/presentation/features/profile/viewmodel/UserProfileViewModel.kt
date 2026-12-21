package io.github.prateekthakur272.xenora.presentation.features.profile.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.usecase.CloseSecretChat
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.domain.model.SharedMediaFilter
import io.github.prateekthakur272.xenora.domain.usecase.LoadSharedMedia
import io.github.prateekthakur272.xenora.domain.usecase.ManageAppSettings
import io.github.prateekthakur272.xenora.domain.usecase.ManageChat
import io.github.prateekthakur272.xenora.domain.usecase.ObserveUserBlocked
import io.github.prateekthakur272.xenora.domain.usecase.RemoveContact
import io.github.prateekthakur272.xenora.domain.usecase.ReportUser
import io.github.prateekthakur272.xenora.domain.usecase.SetUserBlocked
import io.github.prateekthakur272.xenora.domain.usecase.ObserveChat
import io.github.prateekthakur272.xenora.domain.usecase.ObserveUserProfile
import io.github.prateekthakur272.xenora.domain.usecase.OpenPrivateChat
import io.github.prateekthakur272.xenora.domain.usecase.OpenSecretChat
import io.github.prateekthakur272.xenora.domain.usecase.SetChatAutoDeleteTime
import io.github.prateekthakur272.xenora.domain.usecase.SetChatMuted
import io.github.prateekthakur272.xenora.presentation.features.profile.state.ProfileConfirm
import io.github.prateekthakur272.xenora.presentation.features.profile.state.UserProfileUiState
import io.github.prateekthakur272.xenora.presentation.navigation.Destination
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
class UserProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeUser: ObserveUserProfile,
    observeChat: ObserveChat,
    private val openPrivateChat: OpenPrivateChat,
    private val openSecretChat: OpenSecretChat,
    private val setChatMuted: SetChatMuted,
    private val closeSecretChat: CloseSecretChat,
    private val setChatAutoDeleteTime: SetChatAutoDeleteTime,
    private val appSettings: ManageAppSettings,
    observeBlocked: ObserveUserBlocked,
    private val setUserBlocked: SetUserBlocked,
    private val removeContact: RemoveContact,
    private val manageChat: ManageChat,
    private val reportUser: ReportUser,
    private val loadSharedMedia: LoadSharedMedia,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<Destination.UserProfile>()
    val userId: Long = route.userId
    private val targetChatId: Long = route.chatId ?: route.userId

    /** Stops the spinner if Telegram never answers (e.g. the user does not exist). */
    private val gaveUp = MutableStateFlow(false)

    private data class Local(
        val opening: Boolean = false,
        val error: String? = null,
        val notice: String? = null,
        val showEncryptionKey: Boolean = false,
        val showAutoDeletePicker: Boolean = false,
        val confirmCloseSecret: Boolean = false,
        val confirm: ProfileConfirm? = null,
        val report: ReportStep? = null,
        val working: Boolean = false,
        val selectedMediaTab: SharedMediaFilter = SharedMediaFilter.Media,
        val sharedMedia: Map<SharedMediaFilter, List<Message>> = emptyMap(),
        val sharedMediaLoading: Set<SharedMediaFilter> = emptySet(),
        val sharedMediaHasMore: Set<SharedMediaFilter> = emptySet(),
    )
    private val local = MutableStateFlow(Local())

    val state: StateFlow<UserProfileUiState> = combine(
        observeUser(userId),
        observeChat(targetChatId),
        appSettings.settings,
        combine(gaveUp, observeBlocked(userId)) { gave, blocked -> gave to blocked },
        local,
    ) { profile, chat, settings, (gaveUp, blocked), l ->
        val secret = chat?.secretChat
        UserProfileUiState(
            profile = profile,
            loading = profile == null && !gaveUp,
            muted = chat?.isMuted == true,
            opening = l.opening,
            error = l.error,
            notice = l.notice,
            secretChat = secret,
            isSecretKeyVerified = secret?.isVerifiedAgainst(settings.verifiedSecretKeys) == true,
            isSecretKeyChanged = secret?.hasKeyChanged(settings.verifiedSecretKeys) == true,
            showEncryptionKey = l.showEncryptionKey,
            showAutoDeletePicker = l.showAutoDeletePicker,
            confirmCloseSecret = l.confirmCloseSecret,
            blocked = blocked,
            canDeleteForEveryone = chat?.canDeleteForEveryone == true && secret == null,
            confirm = l.confirm,
            report = l.report,
            working = l.working,
            selectedMediaTab = l.selectedMediaTab,
            sharedMedia = l.sharedMedia,
            sharedMediaLoading = l.sharedMediaLoading,
            sharedMediaHasMore = l.sharedMediaHasMore,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserProfileUiState())

    init {
        viewModelScope.launch { delay(8_000); gaveUp.value = true }
        loadMediaPage(SharedMediaFilter.Media, reset = true)
    }

    fun selectMediaTab(tab: SharedMediaFilter) {
        local.update { it.copy(selectedMediaTab = tab) }
        val cur = local.value
        if (tab !in cur.sharedMedia && tab !in cur.sharedMediaLoading) {
            loadMediaPage(tab, reset = true)
        }
    }

    fun loadMoreMedia() {
        val tab = local.value.selectedMediaTab
        if (tab in local.value.sharedMediaLoading || tab !in local.value.sharedMediaHasMore) return
        loadMediaPage(tab, reset = false)
    }

    private fun loadMediaPage(tab: SharedMediaFilter, reset: Boolean) {
        if (state.value.secretChat != null) return
        val existing = if (reset) emptyList() else local.value.sharedMedia[tab].orEmpty()
        val fromId = if (reset) 0L else existing.lastOrNull()?.id ?: 0L
        local.update { it.copy(sharedMediaLoading = it.sharedMediaLoading + tab) }
        viewModelScope.launch {
            val page = try {
                loadSharedMedia(targetChatId, tab, fromMessageId = fromId, limit = SHARED_MEDIA_PAGE_SIZE)
            } catch (_: Exception) {
                emptyList()
            }
            val merged = (existing + page).distinctBy { it.id }
            val hasMore = page.size >= SHARED_MEDIA_PAGE_SIZE
            local.update {
                it.copy(
                    sharedMedia = it.sharedMedia + (tab to merged),
                    sharedMediaLoading = it.sharedMediaLoading - tab,
                    sharedMediaHasMore = if (hasMore) it.sharedMediaHasMore + tab else it.sharedMediaHasMore - tab,
                )
            }
        }
    }

    fun dismissError() = local.update { it.copy(error = null) }
    fun dismissNotice() = local.update { it.copy(notice = null) }

    fun toggleMute() {
        val muted = state.value.muted
        viewModelScope.launch {
            try {
                setChatMuted(targetChatId, !muted)
            } catch (e: AppException) {
                local.update { it.copy(error = e.message ?: "Couldn't change notifications") }
            }
        }
    }

    fun showEncryptionKey() = local.update { it.copy(showEncryptionKey = true) }
    fun dismissEncryptionKey() = local.update { it.copy(showEncryptionKey = false) }

    fun verifyEncryptionKey() {
        val secret = state.value.secretChat ?: return
        val fingerprint = secret.keyHexFingerprint()
        if (fingerprint.isEmpty()) return
        appSettings.setSecretKeyVerified(secret.secretChatId, fingerprint)
        local.update { it.copy(notice = "Encryption key marked as verified") }
    }

    fun revokeEncryptionKey() {
        val secret = state.value.secretChat ?: return
        appSettings.setSecretKeyVerified(secret.secretChatId, null)
        local.update { it.copy(notice = "Key verification removed") }
    }

    fun openAutoDelete() = local.update { it.copy(showAutoDeletePicker = true) }
    fun dismissAutoDelete() = local.update { it.copy(showAutoDeletePicker = false) }

    fun selectAutoDelete(seconds: Int) {
        local.update { it.copy(showAutoDeletePicker = false) }
        viewModelScope.launch {
            try {
                setChatAutoDeleteTime(targetChatId, seconds)
            } catch (e: AppException) {
                local.update { it.copy(error = e.message ?: "Couldn't update self-destruct timer") }
            }
        }
    }

    fun askCloseSecret() = local.update { it.copy(confirmCloseSecret = true) }
    fun dismissCloseSecret() = local.update { it.copy(confirmCloseSecret = false) }

    fun confirmCloseSecret() {
        val secretId = state.value.secretChat?.secretChatId
        local.update { it.copy(confirmCloseSecret = false) }
        if (secretId != null) {
            viewModelScope.launch {
                try {
                    closeSecretChat(secretId)
                    local.update { it.copy(notice = "Secret chat closed") }
                } catch (e: AppException) {
                    local.update { it.copy(error = e.message ?: "Couldn't close secret chat") }
                }
            }
        }
    }

    fun askConfirm(what: ProfileConfirm) = local.update { it.copy(confirm = what) }
    fun dismissConfirm() = local.update { it.copy(confirm = null) }

    /** Blocks the person, or unblocks them when they already are blocked. */
    fun toggleBlock() {
        val block = !state.value.blocked
        local.update { it.copy(confirm = null) }
        runAction("Couldn't update the block list", if (block) "User blocked" else "User unblocked") { setUserBlocked(userId, block) }
    }

    fun deleteContact() {
        local.update { it.copy(confirm = null) }
        runAction("Couldn't delete this contact", "Contact deleted") { removeContact(userId) }
    }

    /** Removes the conversation from the chat list and clears it (optionally for both sides), then leaves this profile. */
    fun deleteChat(forEveryone: Boolean, onDone: () -> Unit) {
        local.update { it.copy(confirm = null) }
        runAction("Couldn't delete this chat", null, onDone) {
            manageChat.delete(targetChatId, leave = false, revoke = forEveryone)
        }
    }

    fun startReport() = sendReport(ByteArray(0), "")
    fun chooseReportOption(id: ByteArray) = sendReport(id, "")
    fun submitReportText(optionId: ByteArray, text: String) = sendReport(optionId, text.trim())
    fun dismissReport() = local.update { it.copy(report = null) }

    private fun sendReport(optionId: ByteArray, text: String) {
        local.update { it.copy(working = true) }
        viewModelScope.launch {
            try {
                when (val step = reportUser(userId, optionId, text)) {
                    ReportStep.Done -> local.update { it.copy(report = null, working = false, notice = "Report sent. Thank you.") }
                    ReportStep.NeedsMessages -> local.update {
                        it.copy(report = null, working = false, error = "To report this, open the chat and report specific messages.")
                    }
                    else -> local.update { it.copy(report = step, working = false) }
                }
            } catch (e: AppException) {
                local.update { it.copy(report = null, working = false, error = e.message ?: "Couldn't send the report") }
            }
        }
    }

    private fun runAction(fallbackError: String, success: String?, onDone: () -> Unit = {}, block: suspend () -> Unit) {
        local.update { it.copy(working = true) }
        viewModelScope.launch {
            try {
                block()
                local.update { it.copy(working = false, notice = success ?: it.notice) }
                onDone()
            } catch (e: AppException) {
                local.update { it.copy(working = false, error = e.message ?: fallbackError) }
            } catch (e: Exception) {
                local.update { it.copy(working = false, error = fallbackError) }
            }
        }
    }

    /** If already viewing a secret chat profile, returns straight to it; otherwise opens the cloud DM. */
    fun openChat(onOpened: (chatId: Long) -> Unit) {
        if (state.value.secretChat != null) {
            onOpened(targetChatId)
            return
        }
        launchChatCreation("Couldn't open this chat", { openPrivateChat(userId) }, onOpened)
    }

    /** Creates an end-to-end encrypted secret chat with this user and opens it. */
    fun startSecretChat(onOpened: (chatId: Long) -> Unit) =
        launchChatCreation("Couldn't start secret chat", { openSecretChat(userId) }, onOpened)

    private fun launchChatCreation(fallbackError: String, create: suspend () -> Long, onOpened: (Long) -> Unit) {
        if (local.value.opening) return
        local.update { it.copy(opening = true, error = null) }
        viewModelScope.launch {
            try {
                val id = create()
                local.update { it.copy(opening = false) }
                onOpened(id)
            } catch (e: AppException) {
                local.update { it.copy(opening = false, error = e.message ?: fallbackError) }
            }
        }
    }

    private companion object {
        const val SHARED_MEDIA_PAGE_SIZE = 30
    }
}
