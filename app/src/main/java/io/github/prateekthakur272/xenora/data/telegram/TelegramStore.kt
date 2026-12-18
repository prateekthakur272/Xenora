package io.github.prateekthakur272.xenora.data.telegram

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.drinkless.tdlib.TdApi
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Key identifying a chat list: "main", "archive" or "folder:<id>". */
fun TdApi.ChatList.key(): String = when (this) {
    is TdApi.ChatListMain -> "main"
    is TdApi.ChatListArchive -> "archive"
    is TdApi.ChatListFolder -> "folder:$chatFolderId"
    else -> "unknown"
}

data class UnreadCounts(
    val messages: Int = 0, val unmutedMessages: Int = 0,
    val chats: Int = 0, val unmutedChats: Int = 0,
    val markedAsUnreadChats: Int = 0, val markedAsUnreadUnmutedChats: Int = 0,
)

/** A change signal for UI that renders cached objects; look the object up again by id. */
sealed interface StoreChange {
    data class Chat(val id: Long) : StoreChange
    data class User(val id: Long) : StoreChange
    data class BasicGroup(val id: Long) : StoreChange
    data class Supergroup(val id: Long) : StoreChange
    data class SecretChat(val id: Int) : StoreChange
    data class File(val id: Int) : StoreChange
}

/**
 * In-memory mirror of what TDLib pushes through updates (TDLib itself persists the data).
 *
 * Every `TdApi.Update*` class must be either registered in [handlers] or listed in
 * [PASSTHROUGH_UPDATES]; `UpdateCoverageTest` fails when a TDLib upgrade adds a new one.
 * Updates in the passthrough list carry no cached state here and are only available on
 * [TelegramClient.updates].
 *
 * Chats, users and groups are the mutable TDLib objects, edited in place on TDLib's
 * single callback thread. Observe [changes] and re-read; don't hold references across
 * suspension points if you need a consistent view.
 */
@Singleton
class TelegramStore @Inject constructor() {
    private val chats = ConcurrentHashMap<Long, TdApi.Chat>()
    private val users = ConcurrentHashMap<Long, TdApi.User>()
    private val userFullInfos = ConcurrentHashMap<Long, TdApi.UserFullInfo>()
    private val basicGroups = ConcurrentHashMap<Long, TdApi.BasicGroup>()
    private val basicGroupFullInfos = ConcurrentHashMap<Long, TdApi.BasicGroupFullInfo>()
    private val supergroups = ConcurrentHashMap<Long, TdApi.Supergroup>()
    private val supergroupFullInfos = ConcurrentHashMap<Long, TdApi.SupergroupFullInfo>()
    private val secretChats = ConcurrentHashMap<Int, TdApi.SecretChat>()
    private val files = ConcurrentHashMap<Int, TdApi.File>()

    private val _changes = MutableSharedFlow<StoreChange>(extraBufferCapacity = 1024)
    val changes: SharedFlow<StoreChange> = _changes.asSharedFlow()

    private val _messageEvents = MutableSharedFlow<MessageEvent>(extraBufferCapacity = 1024)
    val messageEvents: SharedFlow<MessageEvent> = _messageEvents.asSharedFlow()

    private val _connection = MutableStateFlow<TdApi.ConnectionState?>(null)
    val connectionState: StateFlow<TdApi.ConnectionState?> = _connection.asStateFlow()

    private val _options = MutableStateFlow<Map<String, TdApi.OptionValue>>(emptyMap())
    val options: StateFlow<Map<String, TdApi.OptionValue>> = _options.asStateFlow()

    /** Whether the logged-in account has Telegram Premium. Drives the premium feature gate. */
    val isPremium: StateFlow<Boolean> get() = _isPremium.asStateFlow()
    private val _isPremium = MutableStateFlow(false)

    private val _unread = MutableStateFlow<Map<String, UnreadCounts>>(emptyMap())
    val unread: StateFlow<Map<String, UnreadCounts>> = _unread.asStateFlow()

    private val _folders = MutableStateFlow<List<TdApi.ChatFolderInfo>>(emptyList())
    val chatFolders: StateFlow<List<TdApi.ChatFolderInfo>> = _folders.asStateFlow()

    private val _scopeSettings = MutableStateFlow<Map<String, TdApi.ScopeNotificationSettings>>(emptyMap())
    /** Keys: "private", "group", "channel". */
    val scopeNotificationSettings: StateFlow<Map<String, TdApi.ScopeNotificationSettings>> = _scopeSettings.asStateFlow()

    private val _actions = MutableStateFlow<Map<Long, Map<String, TdApi.ChatAction>>>(emptyMap())
    private val _actionsOut = MutableStateFlow<Map<Long, Collection<TdApi.ChatAction>>>(emptyMap())
    /** Who is typing / recording etc., per chat. */
    val chatActions: StateFlow<Map<Long, Collection<TdApi.ChatAction>>> = _actionsOut.asStateFlow()

    private val _onlineCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val chatOnlineMemberCount: StateFlow<Map<Long, Int>> = _onlineCounts.asStateFlow()

    fun chat(id: Long): TdApi.Chat? = chats[id]
    fun user(id: Long): TdApi.User? = users[id]
    fun userFullInfo(id: Long): TdApi.UserFullInfo? = userFullInfos[id]
    fun basicGroup(id: Long): TdApi.BasicGroup? = basicGroups[id]
    fun basicGroupFullInfo(id: Long): TdApi.BasicGroupFullInfo? = basicGroupFullInfos[id]
    fun supergroup(id: Long): TdApi.Supergroup? = supergroups[id]
    fun supergroupFullInfo(id: Long): TdApi.SupergroupFullInfo? = supergroupFullInfos[id]
    fun secretChat(id: Int): TdApi.SecretChat? = secretChats[id]
    fun file(id: Int): TdApi.File? = files[id]
    fun option(name: String): TdApi.OptionValue? = _options.value[name]

    /** Chats in [list], ordered like Telegram shows them (pinned first, then by order). Only chats already received. */
    fun chatsIn(list: TdApi.ChatList): List<TdApi.Chat> {
        val key = list.key()
        return chats.values
            .mapNotNull { c -> c.positions.firstOrNull { it.list.key() == key && it.order != 0L }?.let { c to it } }
            .sortedByDescending { (_, p) -> p.order }
            .map { it.first }
    }

    fun clear() {
        listOf(chats, users, userFullInfos, basicGroups, basicGroupFullInfos, supergroups, supergroupFullInfos, secretChats, files)
            .forEach { it.clear() }
        _isPremium.value = false
        _options.value = emptyMap()
        _unread.value = emptyMap()
        _folders.value = emptyList()
        _actions.value = emptyMap()
        _actionsOut.value = emptyMap()
        _onlineCounts.value = emptyMap()
    }

    /** Applies [update]. Safe to call for any update type. */
    fun handle(update: TdApi.Update) {
        handlers[update.javaClass]?.invoke(update)
    }

    // ---- registration helpers -------------------------------------------------------------

    private val handlers = HashMap<Class<out TdApi.Update>, (TdApi.Update) -> Unit>()

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified T : TdApi.Update> on(noinline block: (T) -> Unit) {
        handlers[T::class.java] = block as (TdApi.Update) -> Unit
    }

    private inline fun <reified T : TdApi.Update> onChat(
        crossinline chatId: (T) -> Long,
        crossinline apply: TdApi.Chat.(T) -> Unit,
    ) = on<T> { u ->
        val id = chatId(u)
        chats[id]?.let { c ->
            synchronized(c) { c.apply(u) }
            _changes.tryEmit(StoreChange.Chat(id))
        }
    }

    private fun setPositions(chat: TdApi.Chat, new: Array<TdApi.ChatPosition>) { chat.positions = new }

    private fun setPosition(chat: TdApi.Chat, p: TdApi.ChatPosition) {
        val key = p.list.key()
        val rest = chat.positions.filter { it.list.key() != key }
        chat.positions = (if (p.order == 0L) rest else rest + p).toTypedArray()
    }

    private fun senderKey(s: TdApi.MessageSender): String = when (s) {
        is TdApi.MessageSenderUser -> "u${s.userId}"
        is TdApi.MessageSenderChat -> "c${s.chatId}"
        else -> "?"
    }

    private fun setUnread(list: TdApi.ChatList, f: (UnreadCounts) -> UnreadCounts) =
        _unread.update { m -> m + (list.key() to f(m[list.key()] ?: UnreadCounts())) }

    init {
        // ---- chats ----
        on<TdApi.UpdateNewChat> { u ->
            chats[u.chat.id] = u.chat
            _changes.tryEmit(StoreChange.Chat(u.chat.id))
        }
        onChat<TdApi.UpdateChatTitle>({ it.chatId }) { title = it.title }
        onChat<TdApi.UpdateChatPhoto>({ it.chatId }) { photo = it.photo }
        onChat<TdApi.UpdateChatLastMessage>({ it.chatId }) { lastMessage = it.lastMessage; setPositions(this, it.positions) }
        onChat<TdApi.UpdateChatPosition>({ it.chatId }) { setPosition(this, it.position) }
        onChat<TdApi.UpdateChatReadInbox>({ it.chatId }) { lastReadInboxMessageId = it.lastReadInboxMessageId; unreadCount = it.unreadCount }
        onChat<TdApi.UpdateChatReadOutbox>({ it.chatId }) {
            lastReadOutboxMessageId = it.lastReadOutboxMessageId
            _messageEvents.tryEmit(MessageEvent.OutboxRead(it.chatId, it.lastReadOutboxMessageId))
        }
        onChat<TdApi.UpdateChatDraftMessage>({ it.chatId }) { draftMessage = it.draftMessage; setPositions(this, it.positions) }
        onChat<TdApi.UpdateChatNotificationSettings>({ it.chatId }) { notificationSettings = it.notificationSettings }
        onChat<TdApi.UpdateChatPermissions>({ it.chatId }) { permissions = it.permissions }
        onChat<TdApi.UpdateChatIsMarkedAsUnread>({ it.chatId }) { isMarkedAsUnread = it.isMarkedAsUnread }
        onChat<TdApi.UpdateChatUnreadMentionCount>({ it.chatId }) { unreadMentionCount = it.unreadMentionCount }
        onChat<TdApi.UpdateChatUnreadReactionCount>({ it.chatId }) { unreadReactionCount = it.unreadReactionCount }
        onChat<TdApi.UpdateChatUnreadPollVoteCount>({ it.chatId }) { unreadPollVoteCount = it.unreadPollVoteCount }
        onChat<TdApi.UpdateChatAddedToList>({ it.chatId }) { val k = it.chatList.key(); chatLists = chatLists.filter { l -> l.key() != k }.plus(it.chatList).toTypedArray() }
        onChat<TdApi.UpdateChatRemovedFromList>({ it.chatId }) { val k = it.chatList.key(); chatLists = chatLists.filter { l -> l.key() != k }.toTypedArray() }
        onChat<TdApi.UpdateChatBlockList>({ it.chatId }) { blockList = it.blockList }
        onChat<TdApi.UpdateChatHasProtectedContent>({ it.chatId }) { hasProtectedContent = it.hasProtectedContent }
        onChat<TdApi.UpdateChatTheme>({ it.chatId }) { theme = it.theme }
        onChat<TdApi.UpdateChatMessageAutoDeleteTime>({ it.chatId }) { messageAutoDeleteTime = it.messageAutoDeleteTime }
        onChat<TdApi.UpdateChatMessageSender>({ it.chatId }) { messageSenderId = it.messageSenderId }
        onChat<TdApi.UpdateChatReplyMarkup>({ it.chatId }) { replyMarkupMessageId = it.replyMarkupMessage?.id ?: 0 }
        onChat<TdApi.UpdateChatVideoChat>({ it.chatId }) { videoChat = it.videoChat }
        onChat<TdApi.UpdateChatViewAsTopics>({ it.chatId }) { viewAsTopics = it.viewAsTopics }
        onChat<TdApi.UpdateChatActionBar>({ it.chatId }) { actionBar = it.actionBar }
        onChat<TdApi.UpdateChatBackground>({ it.chatId }) { background = it.background }
        onChat<TdApi.UpdateChatEmojiStatus>({ it.chatId }) { emojiStatus = it.emojiStatus }
        onChat<TdApi.UpdateChatAccentColors>({ it.chatId }) {
            accentColorId = it.accentColorId; backgroundCustomEmojiId = it.backgroundCustomEmojiId
            upgradedGiftColors = it.upgradedGiftColors; profileAccentColorId = it.profileAccentColorId
            profileBackgroundCustomEmojiId = it.profileBackgroundCustomEmojiId
        }
        onChat<TdApi.UpdateChatPendingJoinRequests>({ it.chatId }) { pendingJoinRequests = it.pendingJoinRequests }
        onChat<TdApi.UpdateChatHasScheduledMessages>({ it.chatId }) { hasScheduledMessages = it.hasScheduledMessages }
        onChat<TdApi.UpdateChatDefaultDisableNotification>({ it.chatId }) { defaultDisableNotification = it.defaultDisableNotification }
        onChat<TdApi.UpdateChatIsTranslatable>({ it.chatId }) { isTranslatable = it.isTranslatable }
        onChat<TdApi.UpdateChatIsMarkedAsSpam>({ it.chatId }) { isMarkedAsSpam = it.isMarkedAsSpam }
        onChat<TdApi.UpdateChatAvailableReactions>({ it.chatId }) { availableReactions = it.availableReactions }
        on<TdApi.UpdateChatAction> { u ->
            val key = senderKey(u.senderId)
            _actions.update { all ->
                val cur = all[u.chatId].orEmpty()
                val next = if (u.action is TdApi.ChatActionCancel) cur - key else cur + (key to u.action)
                if (next.isEmpty()) all - u.chatId else all + (u.chatId to next)
            }
            _actionsOut.value = _actions.value.mapValues { it.value.values }
        }
        on<TdApi.UpdateChatOnlineMemberCount> { u -> _onlineCounts.update { it + (u.chatId to u.onlineMemberCount) } }
        on<TdApi.UpdateChatFolders> { u -> _folders.value = u.chatFolders.toList() }

        // ---- people & groups ----
        on<TdApi.UpdateUser> { u -> users[u.user.id] = u.user; _changes.tryEmit(StoreChange.User(u.user.id)) }
        on<TdApi.UpdateUserStatus> { u -> users[u.userId]?.status = u.status; _changes.tryEmit(StoreChange.User(u.userId)) }
        on<TdApi.UpdateUserFullInfo> { u -> userFullInfos[u.userId] = u.userFullInfo; _changes.tryEmit(StoreChange.User(u.userId)) }
        on<TdApi.UpdateBasicGroup> { u -> basicGroups[u.basicGroup.id] = u.basicGroup; _changes.tryEmit(StoreChange.BasicGroup(u.basicGroup.id)) }
        on<TdApi.UpdateBasicGroupFullInfo> { u -> basicGroupFullInfos[u.basicGroupId] = u.basicGroupFullInfo; _changes.tryEmit(StoreChange.BasicGroup(u.basicGroupId)) }
        on<TdApi.UpdateSupergroup> { u -> supergroups[u.supergroup.id] = u.supergroup; _changes.tryEmit(StoreChange.Supergroup(u.supergroup.id)) }
        on<TdApi.UpdateSupergroupFullInfo> { u -> supergroupFullInfos[u.supergroupId] = u.supergroupFullInfo; _changes.tryEmit(StoreChange.Supergroup(u.supergroupId)) }
        on<TdApi.UpdateSecretChat> { u -> secretChats[u.secretChat.id] = u.secretChat; _changes.tryEmit(StoreChange.SecretChat(u.secretChat.id)) }

        // ---- global state ----
        on<TdApi.UpdateConnectionState> { u -> _connection.value = u.state }
        on<TdApi.UpdateOption> { u ->
            _options.update { if (u.value is TdApi.OptionValueEmpty) it - u.name else it + (u.name to u.value) }
            if (u.name == "is_premium") _isPremium.value = (u.value as? TdApi.OptionValueBoolean)?.value == true
        }
        on<TdApi.UpdateUnreadMessageCount> { u -> setUnread(u.chatList) { it.copy(messages = u.unreadCount, unmutedMessages = u.unreadUnmutedCount) } }
        on<TdApi.UpdateUnreadChatCount> { u ->
            setUnread(u.chatList) {
                it.copy(chats = u.unreadCount, unmutedChats = u.unreadUnmutedCount,
                    markedAsUnreadChats = u.markedAsUnreadCount, markedAsUnreadUnmutedChats = u.markedAsUnreadUnmutedCount)
            }
        }
        on<TdApi.UpdateScopeNotificationSettings> { u ->
            val k = when (u.scope) {
                is TdApi.NotificationSettingsScopePrivateChats -> "private"
                is TdApi.NotificationSettingsScopeGroupChats -> "group"
                is TdApi.NotificationSettingsScopeChannelChats -> "channel"
                else -> "unknown"
            }
            _scopeSettings.update { it + (k to u.notificationSettings) }
        }
        on<TdApi.UpdateFile> { u -> files[u.file.id] = u.file; _changes.tryEmit(StoreChange.File(u.file.id)) }

        // ---- messages (forwarded as typed events; bodies are not cached) ----
        on<TdApi.UpdateNewMessage> { u -> _messageEvents.tryEmit(MessageEvent.New(u.message)) }
        on<TdApi.UpdateMessageContent> { u -> _messageEvents.tryEmit(MessageEvent.ContentChanged(u.chatId, u.messageId, u.newContent)) }
        on<TdApi.UpdateMessageEdited> { u -> _messageEvents.tryEmit(MessageEvent.Edited(u.chatId, u.messageId, u.editDate, u.replyMarkup)) }
        on<TdApi.UpdateDeleteMessages> { u -> _messageEvents.tryEmit(MessageEvent.Deleted(u.chatId, u.messageIds, u.isPermanent, u.fromCache)) }
        on<TdApi.UpdateMessageSendSucceeded> { u -> _messageEvents.tryEmit(MessageEvent.SendSucceeded(u.message, u.oldMessageId)) }
        on<TdApi.UpdateMessageSendFailed> { u -> _messageEvents.tryEmit(MessageEvent.SendFailed(u.message, u.oldMessageId, u.error)) }
        on<TdApi.UpdateMessageInteractionInfo> { u -> _messageEvents.tryEmit(MessageEvent.InteractionInfo(u.chatId, u.messageId, u.interactionInfo)) }
        on<TdApi.UpdateMessageIsPinned> { u -> _messageEvents.tryEmit(MessageEvent.Pinned(u.chatId, u.messageId, u.isPinned)) }
        on<TdApi.UpdateMessageReactions> { u -> _messageEvents.tryEmit(MessageEvent.Reactions(u.chatId, u.messageId, u.reactions)) }
    }

    /** Update types this store handles. Used by the coverage test. */
    internal val handledUpdateClasses: Set<Class<out TdApi.Update>> get() = handlers.keys
}
