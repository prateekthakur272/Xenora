package io.github.prateekthakur272.xenora.domain.model

/** When a user was last online, as much as Telegram's privacy settings let us know. */
sealed interface UserStatus {
    data object Online : UserStatus
    /** [lastSeen] is Unix seconds. */
    data class Offline(val lastSeen: Int) : UserStatus
    data object Recently : UserStatus
    data object LastWeek : UserStatus
    data object LastMonth : UserStatus
    /** Hidden, or not seen for a long time. */
    data object LongAgo : UserStatus
}

data class UserProfile(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val username: String?,
    /** With the leading plus, or null when the user hides it from us. */
    val phone: String?,
    val bio: String?,
    val avatarFileId: Int?,
    val status: UserStatus,
    val isVerified: Boolean = false,
    val isBot: Boolean = false,
    /** True only for accounts that really have Telegram Premium. */
    val isPremium: Boolean = false,
    val isContact: Boolean = false,
    val isSelf: Boolean = false,
    val commonGroups: Int = 0,
) {
    val fullName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Deleted account" }
    val initial: String get() = fullName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
}

/** Availability state while checking a candidate public username with Telegram. */
sealed interface UsernameAvailability {
    data object Idle : UsernameAvailability
    data object Checking : UsernameAvailability
    data object Available : UsernameAvailability
    data object Current : UsernameAvailability
    data class Unavailable(val reason: String) : UsernameAvailability
}

/** What the user typed in the edit-profile form. */
data class ProfileEdit(val firstName: String, val lastName: String, val bio: String, val username: String) {
    /** The first thing wrong with the input, or null when it can be saved. */
    fun validate(): String? = validateName(firstName, lastName) ?: validateBio(bio) ?: validateUsername(username)

    companion object {
        const val MAX_NAME = 64
        const val MAX_BIO = 70
        private val USERNAME = Regex("^[A-Za-z][A-Za-z0-9_]{4,31}$")

        fun validateName(firstName: String, lastName: String = ""): String? = when {
            firstName.isBlank() -> "Enter your first name."
            firstName.trim().length > MAX_NAME || lastName.trim().length > MAX_NAME ->
                "Names can be up to $MAX_NAME characters."
            else -> null
        }

        fun validateBio(bio: String): String? =
            if (bio.length > MAX_BIO) "Bio can be up to $MAX_BIO characters." else null

        fun validateUsername(username: String): String? =
            if (username.isNotEmpty() && !USERNAME.matches(username)) {
                "Usernames are 5 to 32 letters, digits or underscores, and start with a letter."
            } else {
                null
            }
    }
}

/** One answer in Telegram's step-by-step "report" questionnaire. [id] is opaque and handed back to Telegram. */
class ReportOption(val id: ByteArray, val text: String)

/** What Telegram wants next after a report request. */
sealed interface ReportStep {
    /** The report was accepted. */
    data object Done : ReportStep
    /** Ask which of [options] fits best, then continue with the chosen id. */
    data class Choose(val title: String, val options: List<ReportOption>) : ReportStep
    /** Ask for a free-text explanation for the option [optionId]. */
    class Describe(val optionId: ByteArray, val optional: Boolean) : ReportStep
    /** Telegram needs specific messages, which a profile report cannot supply. */
    data object NeedsMessages : ReportStep
}
