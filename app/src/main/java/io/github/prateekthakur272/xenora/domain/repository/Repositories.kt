package io.github.prateekthakur272.xenora.domain.repository

import io.github.prateekthakur272.xenora.domain.model.AuthStep
import io.github.prateekthakur272.xenora.domain.model.AppSettings
import io.github.prateekthakur272.xenora.domain.model.BlockedSender
import io.github.prateekthakur272.xenora.domain.model.OutgoingAttachment
import io.github.prateekthakur272.xenora.domain.model.ChatScopeNotificationSettings
import io.github.prateekthakur272.xenora.domain.model.NotificationScope
import io.github.prateekthakur272.xenora.domain.model.NotificationSoundItem
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleKind
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleSummary
import io.github.prateekthakur272.xenora.domain.model.PrivacySettingKey
import io.github.prateekthakur272.xenora.domain.model.SecuritySummary
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.domain.model.CallPage
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.MessageHit
import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.domain.model.ChatFolder
import io.github.prateekthakur272.xenora.domain.model.FileState
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageActions
import io.github.prateekthakur272.xenora.domain.model.MessageUpdate
import io.github.prateekthakur272.xenora.domain.model.SharedMediaFilter
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.domain.model.UsernameAvailability
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val step: Flow<AuthStep>
    suspend fun submitPhone(phone: String)
    suspend fun submitCode(code: String)
    suspend fun submitEmail(email: String)
    suspend fun submitEmailCode(code: String)
    /** Signs in with a Google ID token instead of an emailed code. */
    suspend fun submitGoogleToken(token: String)
    suspend fun submitPassword(password: String)
    suspend fun register(firstName: String, lastName: String)
    suspend fun resendCode()
    suspend fun requestQrLogin()
    /** Abandons the current login attempt (QR or code) and returns to the phone-number step. */
    suspend fun cancelLogin()
    suspend fun logOut()
    /** Starts a fresh session after logging out. */
    fun restart()
}

interface ChatRepository {
    /** Main chat list, ordered like Telegram shows it. Emits again whenever anything visible changes. */
    fun observeChats(filter: ChatFilter = ChatFilter.All): Flow<List<Chat>>
    fun observeFolders(): Flow<List<ChatFolder>>
    /** Asks the server for more chats; returns false when there are no more. */
    suspend fun loadMoreChats(filter: ChatFilter = ChatFilter.All): Boolean
    fun observeChat(chatId: Long): Flow<Chat?>
    /** Tells Telegram the chat is on screen (needed for live updates and read receipts). */
    suspend fun open(chatId: Long)
    suspend fun close(chatId: Long)
    /** Makes sure a private chat with [userId] exists (people from contacts or profiles may have none yet) and returns its id. */
    suspend fun createPrivateChat(userId: Long): Long
    /** Creates a new end-to-end encrypted secret chat with [userId] and returns its chat id. */
    suspend fun createSecretChat(userId: Long): Long
    /** Permanently closes a secret chat (cannot be reopened once closed). */
    suspend fun closeSecretChat(secretChatId: Int)
    /** Updates the self-destruct / auto-delete timer in seconds (0 disables it). */
    suspend fun setMessageAutoDeleteTime(chatId: Long, seconds: Int)
    /** Mutes the chat's notifications forever, or turns them back on. */
    suspend fun setMuted(chatId: Long, muted: Boolean)
    /** Pins or unpins the chat at the top of its list ([inArchive]: the archive's own pins, else the main list's). */
    suspend fun setPinned(chatId: Long, pinned: Boolean, inArchive: Boolean)
    /** Moves the chat into the archive, or back to the main list. */
    suspend fun setArchived(chatId: Long, archived: Boolean)
    /** Reads everything in the chat, or flags it as unread. */
    suspend fun markRead(chatId: Long)
    suspend fun markUnread(chatId: Long)
    /** Clears all messages in the chat while keeping the chat in your list. */
    suspend fun clearHistory(chatId: Long, revoke: Boolean = false)
    /** Removes the chat from your list and clears its history; groups and channels are left first. */
    suspend fun deleteChat(chatId: Long, leave: Boolean, revoke: Boolean = false)
}

interface MessageRepository {
    /** Newest first. Pass the oldest known id as [fromMessageId] to page back; 0 for the latest. */
    suspend fun history(chatId: Long, fromMessageId: Long, limit: Int): List<Message>
    fun observeUpdates(chatId: Long): Flow<MessageUpdate>
    suspend fun sendPhoto(chatId: Long, localPath: String, width: Int, height: Int, caption: String, replyToMessageId: Long? = null)
    suspend fun sendText(chatId: Long, text: String, replyToMessageId: Long? = null)
    suspend fun sendAttachment(chatId: Long, attachment: OutgoingAttachment, caption: String, replyToMessageId: Long? = null)
    suspend fun actions(chatId: Long, messageId: Long): MessageActions
    suspend fun editText(chatId: Long, messageId: Long, text: String)
    suspend fun delete(chatId: Long, messageIds: List<Long>, forEveryone: Boolean)
    suspend fun forward(fromChatId: Long, toChatId: Long, messageIds: List<Long>, sendCopy: Boolean = false)
    suspend fun setPinned(chatId: Long, messageId: Long, pinned: Boolean)
    suspend fun messageLink(chatId: Long, messageId: Long): String
    /** Searches messages matching [query] inside [chatId], newest first. */
    suspend fun searchMessages(chatId: Long, query: String): List<Message>
    /** Loads shared photos/videos, files, or links in [chatId], newest first. */
    suspend fun sharedMedia(
        chatId: Long,
        filter: SharedMediaFilter,
        fromMessageId: Long = 0L,
        limit: Int = 30,
    ): List<Message> = emptyList()
    suspend fun sendTyping(chatId: Long)
    suspend fun markRead(chatId: Long, messageIds: List<Long>)
}

interface FileRepository {
    /** Current state, then every change. */
    fun observe(fileId: Int): Flow<FileState>
    /** Starts downloading if the file is not on disk yet. Safe to call repeatedly. */
    suspend fun ensureDownloaded(fileId: Int)
    /** Pauses/stops an active or pending download while keeping partial bytes on disk. */
    suspend fun pauseDownload(fileId: Int)
    /** Returns the total known byte size of [fileId], or -1 if unknown. */
    suspend fun fileSize(fileId: Int): Long = -1L
    /**
     * Reads up to [length] bytes of [fileId] starting at [offset] into [buffer] at [bufferOffset],
     * downloading only a bounded chunk if the requested offset is not cached locally yet.
     * Returns byte count read, or -1 at end of stream.
     */
    suspend fun readStreamBytes(
        fileId: Int,
        offset: Long,
        buffer: ByteArray,
        bufferOffset: Int,
        length: Int,
    ): Int = -1
}

interface PremiumRepository {
    /** True only when the logged-in account has Telegram Premium. */
    val isPremium: Flow<Boolean>
}

interface ProfileRepository {
    /** A user's profile. Emits what is known at once, then updates as Telegram sends more (bio, last seen). */
    fun observeUser(userId: Long): Flow<UserProfile?>
    /** The signed-in user's own profile. */
    fun observeMe(): Flow<UserProfile?>
    suspend fun updateName(firstName: String, lastName: String)
    suspend fun updateBio(bio: String)
    /** An empty [username] removes it. */
    suspend fun updateUsername(username: String)
    /** Everyone in the user's Telegram contacts, A to Z. */
    fun observeContacts(): Flow<List<UserProfile>>
    /** Sets the profile photo from an image file on disk. */
    suspend fun setProfilePhoto(path: String)
    /** Removes the active profile photo, if any. */
    suspend fun removeProfilePhoto()
    /** Checks whether [username] can be claimed by the current user. */
    suspend fun checkUsername(username: String): UsernameAvailability
    /** Whether [userId] is on the account's block list. */
    fun observeBlocked(userId: Long): Flow<Boolean>
    suspend fun setBlocked(userId: Long, blocked: Boolean)
    /** Removes [userId] from the Telegram contacts (the chat stays). */
    suspend fun removeContact(userId: Long)
    /** One step of reporting a user; start with empty [optionId] and [text], then pass back what Telegram asked for. */
    suspend fun reportUser(userId: Long, optionId: ByteArray = ByteArray(0), text: String = ""): ReportStep
}

/** Searches across everything the account can see. Each kind is a separate call so results can show up as they arrive. */
interface SearchRepository {
    /** Chats (including archived ones) whose title matches. */
    suspend fun searchChats(query: String): List<Chat>
    /** Contacts whose name or username matches; they may not have a chat yet. */
    suspend fun searchContacts(query: String): List<UserProfile>
    /** Messages whose text matches, newest first, across all chats. */
    suspend fun searchMessages(query: String): List<MessageHit>
}

/** The app's own settings, kept on the device. */
interface SettingsRepository {
    /** The current settings; always has a value, so the first frame is already drawn with the right theme. */
    val settings: kotlinx.coroutines.flow.StateFlow<AppSettings>
    fun setThemeMode(mode: ThemeMode)
    fun setCallNotifications(enabled: Boolean)
    fun setCallRingtone(enabled: Boolean)
    fun setCallVibrate(enabled: Boolean)
    fun setInAppSounds(enabled: Boolean)
    fun setInAppVibrate(enabled: Boolean)
    fun setInAppPreview(enabled: Boolean)
    fun resetNotificationPreferences()
    fun setSecretKeyVerified(secretChatId: Int, fingerprint: String?)
}

/** Telegram privacy rules, sessions, read receipts, and account TTL. */
interface PrivacySecurityRepository {
    fun observePrivacyRules(): Flow<Map<PrivacySettingKey, PrivacyRuleSummary>>
    suspend fun setPrivacyRule(key: PrivacySettingKey, audience: PrivacyRuleKind)
    suspend fun loadSecuritySummary(): SecuritySummary
    suspend fun setShowReadDate(show: Boolean)
    suspend fun setAccountTtlDays(days: Int)
    suspend fun terminateSession(sessionId: Long)
    suspend fun terminateAllOtherSessions()
    suspend fun unblockSender(sender: BlockedSender)
}

/** Telegram notification scope settings and saved notification sounds. */
interface NotificationSettingsRepository {
    fun observeScopeSettings(): Flow<Map<NotificationScope, ChatScopeNotificationSettings>>
    suspend fun refreshScopes()
    suspend fun savedSounds(): List<NotificationSoundItem>
    suspend fun setScopeEnabled(scope: NotificationScope, enabled: Boolean)
    suspend fun setShowPreview(scope: NotificationScope, showPreview: Boolean)
    suspend fun setSound(scope: NotificationScope, soundId: Long)
    suspend fun setDisablePinned(scope: NotificationScope, disablePinned: Boolean)
    suspend fun setDisableMentions(scope: NotificationScope, disableMentions: Boolean)
    suspend fun resetAllNotifications()
}

/** The account's voice and video call history, kept by Telegram as call messages. */
interface CallRepository {
    /** Newest first. Pass the previous page's [CallPage.nextOffset] to page back; empty for the latest. */
    suspend fun history(offset: String, limit: Int, onlyMissed: Boolean): CallPage
}
