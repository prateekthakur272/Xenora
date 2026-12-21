package io.github.prateekthakur272.xenora.presentation.features.profile.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.ProfileEdit
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.domain.model.SecretChatDetails
import io.github.prateekthakur272.xenora.domain.model.SharedMediaFilter
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.model.UsernameAvailability

/** Focused Account settings editor sheet. */
enum class AccountEditField { Photo, Name, Username, Bio, Phone }

/** A destructive profile action waiting for the user's confirmation. */
enum class ProfileConfirm { Block, Unblock, DeleteContact, DeleteChat }

data class UserProfileUiState(
    val profile: UserProfile? = null,
    val loading: Boolean = true,
    /** Whether notifications from this person's chat are muted. */
    val muted: Boolean = false,
    /** True while the chat with this person is being opened, so a second tap does nothing. */
    val opening: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val secretChat: SecretChatDetails? = null,
    val isSecretKeyVerified: Boolean = false,
    val isSecretKeyChanged: Boolean = false,
    val showEncryptionKey: Boolean = false,
    val showAutoDeletePicker: Boolean = false,
    val confirmCloseSecret: Boolean = false,
    val blocked: Boolean = false,
    val canDeleteForEveryone: Boolean = false,
    val confirm: ProfileConfirm? = null,
    /** The current question of the report questionnaire, or null when no report is open. */
    val report: ReportStep? = null,
    /** True while a block, delete or report request is running. */
    val working: Boolean = false,
    val selectedMediaTab: SharedMediaFilter = SharedMediaFilter.Media,
    val sharedMedia: Map<SharedMediaFilter, List<Message>> = emptyMap(),
    val sharedMediaLoading: Set<SharedMediaFilter> = emptySet(),
    val sharedMediaHasMore: Set<SharedMediaFilter> = emptySet(),
)

data class MyProfileUiState(
    val profile: UserProfile? = null,
    val loading: Boolean = true,
    val editing: Boolean = false,
    val activeField: AccountEditField? = null,
    val saving: Boolean = false,
    val error: String? = null,
    val confirmLogout: Boolean = false,
    val uploadingPhoto: Boolean = false,
    val usernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
)

@Stable
class UserProfileActions(
    val onBack: () -> Unit = {},
    /** Open the conversation with this person (creating it if there is none yet). */
    val onMessage: () -> Unit = {},
    val onStartSecretChat: () -> Unit = {},
    val onToggleMute: () -> Unit = {},
    val onShowEncryptionKey: () -> Unit = {},
    val onDismissEncryptionKey: () -> Unit = {},
    val onVerifyEncryptionKey: () -> Unit = {},
    val onRevokeEncryptionKey: () -> Unit = {},
    val onOpenAutoDelete: () -> Unit = {},
    val onDismissAutoDelete: () -> Unit = {},
    val onSelectAutoDelete: (seconds: Int) -> Unit = {},
    val onAskCloseSecret: () -> Unit = {},
    val onDismissCloseSecret: () -> Unit = {},
    val onConfirmCloseSecret: () -> Unit = {},
    val onAskConfirm: (ProfileConfirm) -> Unit = {},
    val onDismissConfirm: () -> Unit = {},
    val onConfirmBlock: () -> Unit = {},
    val onConfirmDeleteContact: () -> Unit = {},
    val onConfirmDeleteChat: (forEveryone: Boolean) -> Unit = {},
    val onStartReport: () -> Unit = {},
    val onChooseReportOption: (ByteArray) -> Unit = {},
    val onSubmitReportText: (optionId: ByteArray, text: String) -> Unit = { _, _ -> },
    val onDismissReport: () -> Unit = {},
    val onDismissNotice: () -> Unit = {},
    val onDismissError: () -> Unit = {},
    val onSelectMediaTab: (SharedMediaFilter) -> Unit = {},
    val onLoadMoreMedia: () -> Unit = {},
)

@Stable
class MyProfileActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onEditInfo: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    /** A new profile photo, already copied to a file this app owns. */
    val onSetPhoto: (path: String) -> Unit = {},
    val onPhotoFailed: () -> Unit = {},
    val onDismissEdit: () -> Unit = {},
    val onSave: (ProfileEdit) -> Unit = {},
    val onOpenField: (AccountEditField) -> Unit = {},
    val onDismissField: () -> Unit = {},
    val onRemovePhoto: () -> Unit = {},
    val onSaveName: (firstName: String, lastName: String) -> Unit = { _, _ -> },
    val onSaveBio: (bio: String) -> Unit = {},
    val onSaveUsername: (username: String) -> Unit = {},
    val onCheckUsername: (username: String) -> Unit = {},
    val onAskLogout: () -> Unit = {},
    val onDismissLogout: () -> Unit = {},
    val onConfirmLogout: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)
