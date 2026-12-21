package io.github.prateekthakur272.xenora.domain.usecase

import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.OutgoingAttachment
import io.github.prateekthakur272.xenora.domain.model.SharedMediaFilter
import io.github.prateekthakur272.xenora.domain.repository.AuthRepository
import io.github.prateekthakur272.xenora.domain.repository.ChatRepository
import io.github.prateekthakur272.xenora.domain.repository.SearchRepository
import io.github.prateekthakur272.xenora.domain.repository.SettingsRepository
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.domain.repository.FileRepository
import io.github.prateekthakur272.xenora.domain.repository.MessageRepository
import io.github.prateekthakur272.xenora.domain.repository.PremiumRepository
import javax.inject.Inject

class ObserveAuthStep @Inject constructor(private val repo: AuthRepository) { operator fun invoke() = repo.step }

class SignIn @Inject constructor(private val repo: AuthRepository) {
    suspend fun phone(v: String) = repo.submitPhone(v.trim())
    suspend fun code(v: String) = repo.submitCode(v.trim())
    suspend fun email(v: String) = repo.submitEmail(v.trim())
    suspend fun emailCode(v: String) = repo.submitEmailCode(v.trim())
    suspend fun google(token: String) = repo.submitGoogleToken(token)
    suspend fun password(v: String) = repo.submitPassword(v)
    suspend fun register(first: String, last: String) = repo.register(first.trim(), last.trim())
    suspend fun resendCode() = repo.resendCode()
    suspend fun qr() = repo.requestQrLogin()
    suspend fun cancel() = repo.cancelLogin()
    suspend fun logOut() = repo.logOut()
    fun restart() = repo.restart()
}

class ObserveChats @Inject constructor(private val repo: ChatRepository) { operator fun invoke(filter: ChatFilter = ChatFilter.All) = repo.observeChats(filter) }
class LoadMoreChats @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(filter: ChatFilter = ChatFilter.All) = repo.loadMoreChats(filter) }
class ObserveChatFolders @Inject constructor(private val repo: ChatRepository) { operator fun invoke() = repo.observeFolders() }
class ObserveChat @Inject constructor(private val repo: ChatRepository) { operator fun invoke(id: Long) = repo.observeChat(id) }

/** Keeps a chat "open" for as long as the screen is visible. */
class OpenChat @Inject constructor(private val repo: ChatRepository) {
    suspend fun open(id: Long) = repo.open(id)
    suspend fun close(id: Long) = repo.close(id)
}

class GetMessageHistory @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long, fromMessageId: Long = 0, limit: Int = 40): List<Message> =
        repo.history(chatId, fromMessageId, limit)
}
class LoadSharedMedia @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(
        chatId: Long,
        filter: SharedMediaFilter,
        fromMessageId: Long = 0L,
        limit: Int = 30,
    ): List<Message> = repo.sharedMedia(chatId, filter, fromMessageId, limit)
}
class ObserveMessageUpdates @Inject constructor(private val repo: MessageRepository) { operator fun invoke(chatId: Long) = repo.observeUpdates(chatId) }

class SendTextMessage @Inject constructor(private val repo: MessageRepository) {
    /** Blank text is ignored. */
    suspend operator fun invoke(chatId: Long, text: String, replyToMessageId: Long? = null) {
        val t = text.trim()
        if (t.isNotEmpty()) repo.sendText(chatId, t, replyToMessageId)
    }
}

class SendPhotoMessage @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long, localPath: String, width: Int, height: Int, caption: String, replyToMessageId: Long? = null) =
        repo.sendPhoto(chatId, localPath, width, height, caption.trim(), replyToMessageId)
}

class SendAttachmentMessage @Inject constructor(private val repo: MessageRepository) {
    /** The caption only applies to kinds that can carry one (video, audio, file). */
    suspend operator fun invoke(chatId: Long, attachment: OutgoingAttachment, caption: String = "", replyToMessageId: Long? = null) =
        repo.sendAttachment(chatId, attachment, caption.trim(), replyToMessageId)
}

class GetMessageActions @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long, messageId: Long) = repo.actions(chatId, messageId)
}

class EditTextMessage @Inject constructor(private val repo: MessageRepository) {
    /** Blank text is ignored (Telegram does not allow empty messages). */
    suspend operator fun invoke(chatId: Long, messageId: Long, text: String) {
        val t = text.trim()
        if (t.isNotEmpty()) repo.editText(chatId, messageId, t)
    }
}

class DeleteMessages @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long, messageIds: List<Long>, forEveryone: Boolean) =
        repo.delete(chatId, messageIds, forEveryone)
}

class ForwardMessages @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(fromChatId: Long, toChatId: Long, messageIds: List<Long>, sendCopy: Boolean = false) {
        if (messageIds.isNotEmpty()) repo.forward(fromChatId, toChatId, messageIds, sendCopy)
    }
}

class PinMessage @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long, messageId: Long, pinned: Boolean) = repo.setPinned(chatId, messageId, pinned)
}

class GetMessageLink @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long, messageId: Long): String = repo.messageLink(chatId, messageId)
}

class SearchChatMessages @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long, query: String): List<Message> = repo.searchMessages(chatId, query.trim())
}

class SendTyping @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long) = repo.sendTyping(chatId)
}

class MarkMessagesRead @Inject constructor(private val repo: MessageRepository) {
    suspend operator fun invoke(chatId: Long, ids: List<Long>) { if (ids.isNotEmpty()) repo.markRead(chatId, ids) }
}

class ObservePremium @Inject constructor(private val repo: PremiumRepository) { operator fun invoke() = repo.isPremium }

class ObserveFile @Inject constructor(private val repo: FileRepository) { operator fun invoke(id: Int) = repo.observe(id) }
class DownloadFile @Inject constructor(private val repo: FileRepository) { suspend operator fun invoke(id: Int) = repo.ensureDownloaded(id) }
class PauseFileDownload @Inject constructor(private val repo: FileRepository) { suspend operator fun invoke(id: Int) = repo.pauseDownload(id) }
class StreamFile @Inject constructor(private val repo: FileRepository) {
    suspend fun size(id: Int): Long = repo.fileSize(id)
    suspend fun read(id: Int, offset: Long, buffer: ByteArray, bufferOffset: Int, length: Int): Int =
        repo.readStreamBytes(id, offset, buffer, bufferOffset, length)
}

class OpenPrivateChat @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(userId: Long): Long = repo.createPrivateChat(userId) }
class OpenSecretChat @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(userId: Long): Long = repo.createSecretChat(userId) }
class CloseSecretChat @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(secretChatId: Int) = repo.closeSecretChat(secretChatId) }
class SetChatAutoDeleteTime @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(chatId: Long, seconds: Int) = repo.setMessageAutoDeleteTime(chatId, seconds) }
class SetChatMuted @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(chatId: Long, muted: Boolean) = repo.setMuted(chatId, muted) }

/** The per-chat actions in the chat list's long-press menu. */
class ManageChat @Inject constructor(private val repo: ChatRepository) {
    suspend fun setPinned(chatId: Long, pinned: Boolean, inArchive: Boolean) = repo.setPinned(chatId, pinned, inArchive)
    suspend fun setArchived(chatId: Long, archived: Boolean) = repo.setArchived(chatId, archived)
    suspend fun setMuted(chatId: Long, muted: Boolean) = repo.setMuted(chatId, muted)
    suspend fun markRead(chatId: Long) = repo.markRead(chatId)
    suspend fun markUnread(chatId: Long) = repo.markUnread(chatId)
    suspend fun clearHistory(chatId: Long, revoke: Boolean = false) = repo.clearHistory(chatId, revoke)
    suspend fun delete(chatId: Long, leave: Boolean, revoke: Boolean = false) = repo.deleteChat(chatId, leave, revoke)
}

/** Global search: chats, contacts and messages. */
class SearchEverything @Inject constructor(private val repo: SearchRepository) {
    suspend fun chats(query: String) = repo.searchChats(query.trim())
    suspend fun contacts(query: String) = repo.searchContacts(query.trim())
    suspend fun messages(query: String) = repo.searchMessages(query.trim())
}

/** The app's own settings (theme and local notification preferences). */
class ManageAppSettings @Inject constructor(private val repo: SettingsRepository) {
    val settings get() = repo.settings
    fun setThemeMode(mode: ThemeMode) = repo.setThemeMode(mode)
    fun setCallNotifications(enabled: Boolean) = repo.setCallNotifications(enabled)
    fun setCallRingtone(enabled: Boolean) = repo.setCallRingtone(enabled)
    fun setCallVibrate(enabled: Boolean) = repo.setCallVibrate(enabled)
    fun setInAppSounds(enabled: Boolean) = repo.setInAppSounds(enabled)
    fun setInAppVibrate(enabled: Boolean) = repo.setInAppVibrate(enabled)
    fun setInAppPreview(enabled: Boolean) = repo.setInAppPreview(enabled)
    fun resetNotificationPreferences() = repo.resetNotificationPreferences()
    fun setSecretKeyVerified(secretChatId: Int, fingerprint: String?) = repo.setSecretKeyVerified(secretChatId, fingerprint)
}
