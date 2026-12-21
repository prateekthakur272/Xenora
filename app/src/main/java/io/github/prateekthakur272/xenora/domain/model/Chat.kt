package io.github.prateekthakur272.xenora.domain.model

/** Which list of chats to show. */
sealed interface ChatFilter {
    data object All : ChatFilter
    data object Archive : ChatFilter
    data class Folder(val id: Int) : ChatFilter
    /** Built-in views of the main list by kind of chat. They are computed here, not Telegram folders. */
    data object Groups : ChatFilter
    data object Channels : ChatFilter
    data object Bots : ChatFilter
}

data class ChatFolder(val id: Int, val title: String)

enum class ChatKind { Private, Group, Channel, Secret }

/** Lifecycle stage of a Telegram Secret Chat. */
enum class SecretChatStage { Pending, Ready, Closed }

/** End-to-end encrypted chat metadata paired with a [Chat] of kind [ChatKind.Secret]. */
data class SecretChatDetails(
    val secretChatId: Int,
    val peerUserId: Long,
    val stage: SecretChatStage,
    val isOutbound: Boolean,
    val autoDeleteSeconds: Int = 0,
    val keyHash: ByteArray = ByteArray(0),
    val layer: Int = 0,
) {
    /**
     * Unpacks TDLib's 36-byte little-endian `keyHash` into 144 2-bit palette indices (`0..3`)
     * representing a 12x12 visual fingerprint grid.
     */
    fun keyColorIndices(): List<Int> {
        if (keyHash.isEmpty()) return emptyList()
        val result = ArrayList<Int>(KEY_GRID_CELLS)
        for (byte in keyHash.take(KEY_GRID_BYTES)) {
            val unsigned = byte.toInt() and 0xFF
            for (shift in 0..6 step 2) {
                result.add((unsigned shr shift) and 0b11)
            }
        }
        return result
    }

    /** Formats the first 32 key bytes as 4 lines of 8 hex pairs, matching Telegram's fingerprint layout. */
    fun keyHexFingerprint(): String {
        if (keyHash.isEmpty()) return ""
        return keyHash.take(32)
            .map { "%02X".format(it.toInt() and 0xFF) }
            .chunked(8)
            .joinToString("\n") { it.joinToString(" ") }
    }

    /** True when the current [keyHash] matches the fingerprint verified on this device. */
    fun isVerifiedAgainst(verifiedKeys: Map<Int, String>): Boolean {
        val current = keyHexFingerprint()
        return current.isNotEmpty() && verifiedKeys[secretChatId] == current
    }

    /** True when a different fingerprint was previously verified for this chat (key rotated). */
    fun hasKeyChanged(verifiedKeys: Map<Int, String>): Boolean {
        val saved = verifiedKeys[secretChatId] ?: return false
        val current = keyHexFingerprint()
        return current.isNotEmpty() && saved != current
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SecretChatDetails) return false
        return secretChatId == other.secretChatId &&
            peerUserId == other.peerUserId &&
            stage == other.stage &&
            isOutbound == other.isOutbound &&
            autoDeleteSeconds == other.autoDeleteSeconds &&
            keyHash.contentEquals(other.keyHash) &&
            layer == other.layer
    }

    override fun hashCode(): Int {
        var result = secretChatId
        result = 31 * result + peerUserId.hashCode()
        result = 31 * result + stage.hashCode()
        result = 31 * result + isOutbound.hashCode()
        result = 31 * result + autoDeleteSeconds
        result = 31 * result + keyHash.contentHashCode()
        result = 31 * result + layer
        return result
    }

    companion object {
        private const val KEY_GRID_BYTES = 36
        private const val KEY_GRID_CELLS = 144
    }
}

/** Concise label for a secret chat / auto-delete timer value in seconds. */
fun formatAutoDeleteDuration(seconds: Int): String = when {
    seconds <= 0 -> "Off"
    seconds < 60 -> "${seconds}s"
    seconds < 3600 -> "${seconds / 60}m"
    seconds < 86_400 -> "${seconds / 3600}h"
    seconds % 604_800 == 0 -> "${seconds / 604_800}w"
    else -> "${seconds / 86_400}d"
}

const val SAVED_MESSAGES_TITLE = "Saved Messages"

data class Chat(
    val id: Long,
    val title: String,
    val kind: ChatKind,
    val lastMessagePreview: String,
    /** Unix seconds, 0 if the chat is empty. */
    val lastMessageDate: Int,
    val unreadCount: Int,
    val isPinned: Boolean,
    val isMuted: Boolean,
    /** Display text of who is typing, or null. */
    val activity: String?,
    /** TDLib file id of the avatar thumbnail, or null (show [initial]). */
    val avatarFileId: Int? = null,
    /** Telegram's blue check: an official or verified account, group or channel. */
    val isVerified: Boolean = false,
    val isBot: Boolean = false,
    /** Delivery state of the last message when it is yours (for the ticks in the list); null if it is not. */
    val lastMessageStatus: DeliveryStatus? = null,
    /** Auto-delete / self-destruct timer in seconds (0 when disabled). */
    val autoDeleteSeconds: Int = 0,
    /** True when the user can also clear or delete this chat for the other participant. */
    val canDeleteForEveryone: Boolean = false,
    /** Populated when [kind] is [ChatKind.Secret]. */
    val secretChat: SecretChatDetails? = null,
    /** True for the signed-in user's own private chat ("Saved Messages"). */
    val isSavedMessages: Boolean = false,
) {
    val initial: String get() = title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
}

/** Whether this chat belongs in [filter]. Telegram lists (All, Archive, folders) are already split server-side. */
fun Chat.matches(filter: ChatFilter): Boolean = when (filter) {
    ChatFilter.Groups -> kind == ChatKind.Group
    ChatFilter.Channels -> kind == ChatKind.Channel
    ChatFilter.Bots -> isBot
    else -> true
}
