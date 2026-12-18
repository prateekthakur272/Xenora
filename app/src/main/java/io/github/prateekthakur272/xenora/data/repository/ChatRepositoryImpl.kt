package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.mapper.TdMapper
import io.github.prateekthakur272.xenora.data.telegram.StoreChange
import io.github.prateekthakur272.xenora.data.telegram.TdException
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.domain.model.ChatFolder
import io.github.prateekthakur272.xenora.domain.model.matches
import io.github.prateekthakur272.xenora.domain.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(FlowPreview::class)
@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val client: TelegramClient,
    private val mapper: TdMapper,
) : ChatRepository {
    private val store get() = client.store

    /** Fires when a chat/user/secret chat changed or someone started/stopped typing. */
    private fun triggers(chatId: Long? = null): Flow<Unit> = merge(
        store.changes.filter { c ->
            if (chatId == null) c is StoreChange.Chat || c is StoreChange.User || c is StoreChange.SecretChat
            else (c is StoreChange.Chat && c.id == chatId) || c is StoreChange.User || c is StoreChange.SecretChat
        }.map { },
        store.chatActions.map { },
    ).onStart { emit(Unit) }.conflate()

    private fun ChatFilter.toTd(): TdApi.ChatList = when (this) {
        // The by-kind views are slices of the main list.
        ChatFilter.All, ChatFilter.Groups, ChatFilter.Channels, ChatFilter.Bots -> TdApi.ChatListMain()
        ChatFilter.Archive -> TdApi.ChatListArchive()
        is ChatFilter.Folder -> TdApi.ChatListFolder(id)
    }

    override fun observeChats(filter: ChatFilter): Flow<List<Chat>> {
        val list = filter.toTd()
        // TDLib streams many small updates while the list fills at start; settle briefly so rows do not jump around.
        return triggers().debounce(CHAT_LIST_SETTLE_MS).map { store.chatsIn(list).map { mapper.chat(it, list) }.filter { it.matches(filter) } }.flowOn(Dispatchers.Default)
    }

    override fun observeFolders(): Flow<List<ChatFolder>> =
        store.chatFolders.map { l -> l.map { ChatFolder(it.id, it.name.text.text) } }

    override fun observeChat(chatId: Long): Flow<Chat?> =
        triggers(chatId).map { store.chat(chatId)?.let(mapper::chat) }.flowOn(Dispatchers.Default)

    override suspend fun loadMoreChats(filter: ChatFilter): Boolean = try {
        client.request(TdApi.LoadChats(filter.toTd(), 30))
        true
    } catch (e: TdException) {
        if (e.code == 404) false else throw e // 404 = the whole list is already loaded
    }

    override suspend fun createPrivateChat(userId: Long): Long = client.request(TdApi.CreatePrivateChat(userId, false)).id

    override suspend fun createSecretChat(userId: Long): Long = client.request(TdApi.CreateNewSecretChat(userId)).id

    override suspend fun closeSecretChat(secretChatId: Int) {
        client.request(TdApi.CloseSecretChat(secretChatId))
    }

    override suspend fun setMessageAutoDeleteTime(chatId: Long, seconds: Int) {
        client.request(TdApi.SetChatMessageAutoDeleteTime(chatId, seconds))
    }

    override suspend fun setMuted(chatId: Long, muted: Boolean) {
        val current = store.chat(chatId)?.notificationSettings
        // Copy every field: a fresh object would silently reset sound, previews and the rest to "custom: off".
        val s = TdApi.ChatNotificationSettings().apply {
            if (current != null) {
                useDefaultMuteFor = current.useDefaultMuteFor; muteFor = current.muteFor
                useDefaultSound = current.useDefaultSound; soundId = current.soundId
                useDefaultShowPreview = current.useDefaultShowPreview; showPreview = current.showPreview
                useDefaultMuteStories = current.useDefaultMuteStories; muteStories = current.muteStories
                useDefaultStorySound = current.useDefaultStorySound; storySoundId = current.storySoundId
                useDefaultShowStoryPoster = current.useDefaultShowStoryPoster; showStoryPoster = current.showStoryPoster
                useDefaultDisablePinnedMessageNotifications = current.useDefaultDisablePinnedMessageNotifications
                disablePinnedMessageNotifications = current.disablePinnedMessageNotifications
                useDefaultDisableMentionNotifications = current.useDefaultDisableMentionNotifications
                disableMentionNotifications = current.disableMentionNotifications
            } else {
                useDefaultSound = true; useDefaultShowPreview = true; useDefaultMuteStories = true; useDefaultStorySound = true
                useDefaultShowStoryPoster = true; useDefaultDisablePinnedMessageNotifications = true; useDefaultDisableMentionNotifications = true
            }
            useDefaultMuteFor = false
            muteFor = if (muted) MUTE_FOREVER else 0
        }
        client.request(TdApi.SetChatNotificationSettings(chatId, s))
    }

    override suspend fun setPinned(chatId: Long, pinned: Boolean, inArchive: Boolean) {
        val list = if (inArchive) TdApi.ChatListArchive() else TdApi.ChatListMain()
        client.request(TdApi.ToggleChatIsPinned(list, chatId, pinned))
    }

    override suspend fun setArchived(chatId: Long, archived: Boolean) {
        client.request(TdApi.AddChatToList(chatId, if (archived) TdApi.ChatListArchive() else TdApi.ChatListMain()))
    }

    override suspend fun markRead(chatId: Long) {
        val last = store.chat(chatId)?.lastMessage?.id
        if (last != null) client.request(TdApi.ViewMessages(chatId, longArrayOf(last), null, true))
        client.request(TdApi.ToggleChatIsMarkedAsUnread(chatId, false))
    }

    override suspend fun markUnread(chatId: Long) { client.request(TdApi.ToggleChatIsMarkedAsUnread(chatId, true)) }

    override suspend fun clearHistory(chatId: Long, revoke: Boolean) {
        client.request(TdApi.DeleteChatHistory(chatId, false, revoke))
    }

    override suspend fun deleteChat(chatId: Long, leave: Boolean, revoke: Boolean) {
        val secretType = store.chat(chatId)?.type as? TdApi.ChatTypeSecret
        if (secretType != null && store.secretChat(secretType.secretChatId)?.state !is TdApi.SecretChatStateClosed) {
            runCatching { client.request(TdApi.CloseSecretChat(secretType.secretChatId)) }
        }
        if (leave) client.request(TdApi.LeaveChat(chatId))
        client.request(TdApi.DeleteChatHistory(chatId, true, revoke))
    }

    private companion object {
        const val MUTE_FOREVER = Int.MAX_VALUE
        const val CHAT_LIST_SETTLE_MS = 80L
    }

    override suspend fun open(chatId: Long) {
        client.request(TdApi.OpenChat(chatId))
        // "Mark as unread" is a manual flag that reading messages does not clear, so opening the chat has to.
        if (store.chat(chatId)?.isMarkedAsUnread == true) client.request(TdApi.ToggleChatIsMarkedAsUnread(chatId, false))
    }
    override suspend fun close(chatId: Long) { client.request(TdApi.CloseChat(chatId)) }
}
