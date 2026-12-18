package io.github.prateekthakur272.xenora.domain.model

/** Audience options for Telegram user privacy rules. */
enum class PrivacyRuleKind(val label: String) {
    Everyone("Everybody"),
    Contacts("My contacts"),
    Nobody("Nobody"),
}

/** Supported Telegram privacy settings exposed in Privacy & Security. */
enum class PrivacySettingKey(val title: String, val supportsNobody: Boolean = true) {
    PhoneNumber("Phone number"),
    LastSeen("Last seen & online"),
    ProfilePhotos("Profile photos"),
    Bio("Bio"),
    ForwardedMessages("Forwarded messages"),
    Calls("Calls"),
    PeerToPeerCalls("Peer-to-peer in calls"),
    ChatInvites("Group & channel invites", supportsNobody = false),
    VoiceMessages("Voice & video messages"),
}

/** Resolved audience rule and exception counts for a [PrivacySettingKey]. */
data class PrivacyRuleSummary(
    val audience: PrivacyRuleKind,
    val allowExceptions: Int = 0,
    val restrictExceptions: Int = 0,
) {
    fun displayLabel(): String {
        val extras = buildList {
            if (allowExceptions > 0) add("+$allowExceptions")
            if (restrictExceptions > 0) add("-$restrictExceptions")
        }
        return if (extras.isEmpty()) audience.label else "${audience.label} (${extras.joinToString(", ")})"
    }
}

/** An active logged-in Telegram session on another or current device. */
data class ActiveSession(
    val id: Long,
    val appName: String,
    val appVersion: String,
    val deviceModel: String,
    val platform: String,
    val systemVersion: String,
    val location: String,
    val ip: String,
    val lastActiveDate: Int,
    val isCurrent: Boolean,
    val isOfficial: Boolean,
)

/** A blocked user or chat from Telegram's main block list. */
data class BlockedSender(
    val senderId: Long,
    val isUser: Boolean,
    val title: String,
    val username: String?,
)

/** Summary of Telegram security and privacy controls beyond per-rule settings. */
data class SecuritySummary(
    val hasPassword: Boolean = false,
    val passwordHint: String? = null,
    val recoveryEmail: String? = null,
    val accountTtlDays: Int = 180,
    val showReadDate: Boolean = true,
    val sessions: List<ActiveSession> = emptyList(),
    val blockedCount: Int = 0,
    val blockedSenders: List<BlockedSender> = emptyList(),
)

/** Telegram notification scopes (private chats, groups, channels). */
enum class NotificationScope(val key: String, val title: String) {
    PrivateChats("private", "Private chats"),
    GroupChats("group", "Groups"),
    ChannelChats("channel", "Channels"),
}

/** Notification configuration for one [NotificationScope]. */
data class ChatScopeNotificationSettings(
    val scope: NotificationScope,
    val enabled: Boolean = true,
    val showPreview: Boolean = true,
    val soundId: Long = DEFAULT_SOUND_ID,
    val disablePinned: Boolean = false,
    val disableMentions: Boolean = false,
) {
    companion object {
        const val SOUND_OFF_ID = 0L
        const val DEFAULT_SOUND_ID = -1L
    }
}

/** A notification sound available on the Telegram account. */
data class NotificationSoundItem(
    val id: Long,
    val title: String,
)
