package io.github.prateekthakur272.xenora.presentation.features.chat.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.di.ApplicationScope
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageActions
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.domain.model.applying
import io.github.prateekthakur272.xenora.domain.usecase.CloseSecretChat
import io.github.prateekthakur272.xenora.domain.usecase.DeleteMessages
import io.github.prateekthakur272.xenora.domain.usecase.EditTextMessage
import io.github.prateekthakur272.xenora.domain.usecase.ForwardMessages
import io.github.prateekthakur272.xenora.domain.usecase.GetMessageActions
import io.github.prateekthakur272.xenora.domain.usecase.GetMessageHistory
import io.github.prateekthakur272.xenora.domain.usecase.GetMessageLink
import io.github.prateekthakur272.xenora.domain.usecase.ManageAppSettings
import io.github.prateekthakur272.xenora.domain.usecase.ManageChat
import io.github.prateekthakur272.xenora.domain.usecase.MarkMessagesRead
import io.github.prateekthakur272.xenora.domain.usecase.ObserveChat
import io.github.prateekthakur272.xenora.domain.usecase.ObserveChats
import io.github.prateekthakur272.xenora.domain.usecase.ObserveUserBlocked
import io.github.prateekthakur272.xenora.domain.usecase.ObserveUserProfile
import io.github.prateekthakur272.xenora.domain.usecase.RemoveContact
import io.github.prateekthakur272.xenora.domain.usecase.ReportUser
import io.github.prateekthakur272.xenora.domain.usecase.SetUserBlocked
import io.github.prateekthakur272.xenora.domain.usecase.ObserveMessageUpdates
import io.github.prateekthakur272.xenora.domain.usecase.OpenChat
import io.github.prateekthakur272.xenora.domain.usecase.PinMessage
import io.github.prateekthakur272.xenora.domain.usecase.SearchChatMessages
import io.github.prateekthakur272.xenora.domain.model.OutgoingAttachment
import io.github.prateekthakur272.xenora.domain.usecase.SendAttachmentMessage
import io.github.prateekthakur272.xenora.domain.usecase.SendPhotoMessage
import io.github.prateekthakur272.xenora.domain.usecase.SendTextMessage
import io.github.prateekthakur272.xenora.domain.usecase.SendTyping
import io.github.prateekthakur272.xenora.domain.usecase.SetChatAutoDeleteTime
import io.github.prateekthakur272.xenora.presentation.features.chat.state.ChatUiState
import io.github.prateekthakur272.xenora.presentation.features.profile.state.ProfileConfirm
import io.github.prateekthakur272.xenora.presentation.navigation.Destination
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeChat: ObserveChat,
    observeChats: ObserveChats,
    private val getHistory: GetMessageHistory,
    private val observeUpdates: ObserveMessageUpdates,
    private val sendText: SendTextMessage,
    private val markRead: MarkMessagesRead,
    private val getActions: GetMessageActions,
    private val editText: EditTextMessage,
    private val deleteMessages: DeleteMessages,
    private val forwardMessages: ForwardMessages,
    private val pinMessage: PinMessage,
    private val getMessageLink: GetMessageLink,
    private val sendTyping: SendTyping,
    private val sendPhotoMessage: SendPhotoMessage,
    private val sendAttachmentMessage: SendAttachmentMessage,
    private val openChat: OpenChat,
    private val closeSecretChat: CloseSecretChat,
    private val setChatAutoDeleteTime: SetChatAutoDeleteTime,
    private val manageChat: ManageChat,
    private val searchChatMessages: SearchChatMessages,
    private val appSettings: ManageAppSettings,
    private val observeUser: ObserveUserProfile,
    private val observeBlocked: ObserveUserBlocked,
    private val setUserBlocked: SetUserBlocked,
    private val removeContact: RemoveContact,
    private val reportUser: ReportUser,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {
    val chatId: Long = savedStateHandle.toRoute<Destination.Chat>().chatId

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()
    private val alreadyMarked = HashSet<Long>()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            combine(observeChat(chatId), appSettings.settings) { c, s -> c to s.verifiedSecretKeys }
                .collect { (c, verifiedKeys) ->
                    val secret = c?.secretChat
                    _state.update {
                        it.copy(
                            chat = c,
                            isSecretKeyVerified = secret?.isVerifiedAgainst(verifiedKeys) == true,
                            isSecretKeyChanged = secret?.hasKeyChanged(verifiedKeys) == true,
                        )
                    }
                }
        }
        observePeer(observeChat)
        viewModelScope.launch { observeChats().collect { chats -> _state.update { it.copy(forwardTargets = chats) } } }
        viewModelScope.launch {
            try { openChat.open(chatId) } catch (_: AppException) { /* live updates still work without it */ }
            // Subscribe before loading so nothing arriving during the load is lost.
            val pending = Channel<io.github.prateekthakur272.xenora.domain.model.MessageUpdate>(Channel.UNLIMITED)
            launch(start = CoroutineStart.UNDISPATCHED) { observeUpdates(chatId).collect { pending.send(it) } }
            try {
                val first = getHistory(chatId)
                _state.update { it.copy(messages = first, loading = false, reachedStart = first.isEmpty()) }
                markVisibleRead()
            } catch (e: AppException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
            for (u in pending) {
                _state.update { state ->
                    val nextMessages = state.messages.applying(u)
                    val remainingIds = nextMessages.mapTo(HashSet()) { it.id }
                    val nextSelected = state.selectedIds.filterTo(HashSet()) { it in remainingIds }
                    state.copy(
                        messages = nextMessages,
                        selectedIds = nextSelected,
                        selectionActions = if (nextSelected.isEmpty()) emptyMap() else state.selectionActions.filterKeys { it in nextSelected },
                    )
                }
                markVisibleRead()
            }
        }
    }

    /** Follows the other person of a private or secret chat (profile and block state) for the menu actions. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePeer(observeChat: ObserveChat) {
        viewModelScope.launch {
            observeChat(chatId)
                .map { c ->
                    when (c?.kind) {
                        ChatKind.Private -> c.id
                        ChatKind.Secret -> c.secretChat?.peerUserId
                        else -> null
                    }
                }
                .distinctUntilChanged()
                .flatMapLatest { id ->
                    if (id == null) kotlinx.coroutines.flow.flowOf<Pair<io.github.prateekthakur272.xenora.domain.model.UserProfile?, Boolean>>(null to false)
                    else combine(observeUser(id), observeBlocked(id)) { p, b -> p to b }
                }
                .collect { (p, b) -> _state.update { it.copy(peer = p, peerBlocked = b) } }
        }
    }

    fun askPeerConfirm(what: ProfileConfirm) = _state.update { it.copy(confirmPeer = what) }
    fun dismissPeerConfirm() = _state.update { it.copy(confirmPeer = null) }

    fun toggleBlock() {
        val peerId = _state.value.peer?.id ?: return
        val block = !_state.value.peerBlocked
        _state.update { it.copy(confirmPeer = null) }
        launchSafely {
            setUserBlocked(peerId, block)
            _state.update { it.copy(notice = if (block) "User blocked" else "User unblocked") }
        }
    }

    fun deleteContact() {
        val peerId = _state.value.peer?.id ?: return
        _state.update { it.copy(confirmPeer = null) }
        launchSafely {
            removeContact(peerId)
            _state.update { it.copy(notice = "Contact deleted") }
        }
    }

    fun startReport() = sendReport(ByteArray(0), "")
    fun chooseReportOption(id: ByteArray) = sendReport(id, "")
    fun submitReportText(optionId: ByteArray, text: String) = sendReport(optionId, text.trim())
    fun dismissReport() = _state.update { it.copy(report = null) }

    private fun sendReport(optionId: ByteArray, text: String) {
        val peerId = _state.value.peer?.id ?: return
        viewModelScope.launch {
            try {
                when (val step = reportUser(peerId, optionId, text)) {
                    ReportStep.Done -> _state.update { it.copy(report = null, notice = "Report sent. Thank you.") }
                    ReportStep.NeedsMessages -> _state.update {
                        it.copy(report = null, error = "To report this, select specific messages and report them.")
                    }
                    else -> _state.update { it.copy(report = step) }
                }
            } catch (e: AppException) {
                _state.update { it.copy(report = null, error = e.message ?: "Couldn't send the report") }
            }
        }
    }

    fun loadOlder() {
        val s = _state.value
        if (s.loading || s.loadingOlder || s.reachedStart) return
        val oldest = s.messages.lastOrNull()?.id ?: return
        _state.update { it.copy(loadingOlder = true) }
        viewModelScope.launch {
            try {
                val older = getHistory(chatId, fromMessageId = oldest)
                _state.update { st ->
                    val known = st.messages.mapTo(HashSet()) { it.id }
                    st.copy(
                        messages = st.messages + older.filter { it.id !in known },
                        loadingOlder = false,
                        reachedStart = older.isEmpty(),
                    )
                }
            } catch (e: AppException) {
                _state.update { it.copy(loadingOlder = false, error = e.message) }
            }
        }
    }

    /** Sends a new message, or saves the edit when one is in progress. */
    fun submit(text: String) {
        val s = _state.value
        _state.update { it.copy(replyingTo = null, editing = null) }
        launchSafely {
            val editing = s.editing
            if (editing != null) editText(chatId, editing.id, text) else sendText(chatId, text, s.replyingTo?.id)
        }
    }

    /** [path] must be a local image file; the caption is whatever the user had typed. */
    fun sendPhoto(path: String, width: Int, height: Int, caption: String) {
        val replyId = _state.value.replyingTo?.id
        _state.update { it.copy(replyingTo = null, editing = null) }
        launchSafely { sendPhotoMessage(chatId, path, width, height, caption, replyId) }
    }

    /** Video, music, file, location or contact; [caption] is ignored for the kinds that cannot carry one. */
    fun sendAttachment(attachment: OutgoingAttachment, caption: String) {
        val replyId = _state.value.replyingTo?.id
        _state.update { it.copy(replyingTo = null, editing = null) }
        launchSafely { sendAttachmentMessage(chatId, attachment, caption, replyId) }
    }

    fun reportError(message: String) = _state.update { it.copy(error = message) }

    fun toggleSelect(message: Message) {
        val current = _state.value
        val nextIds = if (message.id in current.selectedIds) current.selectedIds - message.id else current.selectedIds + message.id
        if (nextIds.isEmpty()) {
            clearSelection()
            return
        }
        _state.update { it.copy(selectedIds = nextIds) }
        if (message.id in nextIds && message.id !in current.selectionActions) {
            viewModelScope.launch {
                try {
                    val resolved = getActions(chatId, message.id)
                    _state.update { state ->
                        if (message.id in state.selectedIds) {
                            state.copy(selectionActions = state.selectionActions + (message.id to resolved))
                        } else {
                            state
                        }
                    }
                } catch (e: AppException) {
                    _state.update { it.copy(error = e.message) }
                }
            }
        }
    }

    fun clearSelection() = _state.update { it.copy(selectedIds = emptySet(), selectionActions = emptyMap()) }

    fun startReply(m: Message) =
        _state.update { it.copy(replyingTo = m, editing = null, selectedIds = emptySet(), selectionActions = emptyMap()) }

    fun quickReply(m: Message) {
        if (m.status == DeliveryStatus.Sending || m.status == DeliveryStatus.Failed) return
        val cached = _state.value.selectionActions[m.id]
        if (cached != null) {
            if (cached.canReply) startReply(m)
            return
        }
        viewModelScope.launch {
            val canReply = runCatching { getActions(chatId, m.id).canReply }.getOrDefault(true)
            if (canReply) startReply(m)
        }
    }

    fun startEdit(m: Message) =
        _state.update { it.copy(editing = m, replyingTo = null, selectedIds = emptySet(), selectionActions = emptyMap()) }

    fun cancelCompose() = _state.update { it.copy(replyingTo = null, editing = null) }

    fun deleteSelected(messageIds: List<Long>, forEveryone: Boolean) {
        clearSelection()
        if (messageIds.isNotEmpty()) {
            launchSafely { deleteMessages(chatId, messageIds, forEveryone) }
        }
    }

    fun openForward(messageIds: List<Long>, canHideSender: Boolean) {
        if (messageIds.isEmpty()) return
        _state.update { it.copy(forwardingIds = messageIds, canHideSenderOnForward = canHideSender) }
    }

    fun dismissForward() {
        if (!_state.value.forwarding) _state.update { it.copy(forwardingIds = emptyList()) }
    }

    fun forwardTo(target: Chat, hideSender: Boolean) {
        val ids = _state.value.forwardingIds
        if (ids.isEmpty() || _state.value.forwarding) return
        _state.update { it.copy(forwarding = true, error = null) }
        viewModelScope.launch {
            try {
                forwardMessages(chatId, target.id, ids, sendCopy = hideSender)
                _state.update {
                    it.copy(
                        forwarding = false,
                        forwardingIds = emptyList(),
                        selectedIds = emptySet(),
                        selectionActions = emptyMap(),
                        notice = "Forwarded to ${target.title}",
                    )
                }
            } catch (e: AppException) {
                _state.update { it.copy(forwarding = false, error = e.message ?: "Couldn't forward messages") }
            }
        }
    }

    fun togglePin(message: Message) {
        clearSelection()
        val pin = !message.isPinned
        launchSafely {
            pinMessage(chatId, message.id, pin)
            _state.update { it.copy(notice = if (pin) "Message pinned" else "Message unpinned") }
        }
    }

    fun copyLink(message: Message) {
        clearSelection()
        launchSafely {
            val link = getMessageLink(chatId, message.id)
            _state.update { it.copy(copiedText = link, notice = "Message link copied") }
        }
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }
    fun consumeCopiedText() = _state.update { it.copy(copiedText = null) }

    private var lastTypingSent = 0L

    /** Tells the other side we are typing, at most every 4 seconds. */
    fun onTyping() {
        val now = System.currentTimeMillis()
        if (now - lastTypingSent < 4_000) return
        lastTypingSent = now
        viewModelScope.launch { try { sendTyping(chatId) } catch (_: AppException) { } }
    }

    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try { block() } catch (e: AppException) { _state.update { it.copy(error = e.message) } }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun showEncryptionKey() = _state.update { it.copy(showEncryptionKey = true) }
    fun dismissEncryptionKey() = _state.update { it.copy(showEncryptionKey = false) }

    fun verifyEncryptionKey() {
        val secret = _state.value.chat?.secretChat ?: return
        val fingerprint = secret.keyHexFingerprint()
        if (fingerprint.isEmpty()) return
        appSettings.setSecretKeyVerified(secret.secretChatId, fingerprint)
        _state.update { it.copy(notice = "Encryption key marked as verified") }
    }

    fun revokeEncryptionKey() {
        val secret = _state.value.chat?.secretChat ?: return
        appSettings.setSecretKeyVerified(secret.secretChatId, null)
        _state.update { it.copy(notice = "Key verification removed") }
    }

    fun openAutoDelete() = _state.update { it.copy(showAutoDeletePicker = true) }
    fun dismissAutoDelete() = _state.update { it.copy(showAutoDeletePicker = false) }

    fun selectAutoDelete(seconds: Int) {
        _state.update { it.copy(showAutoDeletePicker = false) }
        launchSafely { setChatAutoDeleteTime(chatId, seconds) }
    }

    fun askCloseSecret() = _state.update { it.copy(confirmCloseSecret = true) }
    fun dismissCloseSecret() = _state.update { it.copy(confirmCloseSecret = false) }

    fun confirmCloseSecret() {
        val secretId = _state.value.chat?.secretChat?.secretChatId
        _state.update { it.copy(confirmCloseSecret = false) }
        if (secretId != null) launchSafely { closeSecretChat(secretId) }
    }

    fun toggleMute() {
        val muted = _state.value.chat?.isMuted ?: return
        launchSafely {
            manageChat.setMuted(chatId, !muted)
            _state.update { it.copy(notice = if (muted) "Notifications enabled" else "Notifications muted") }
        }
    }

    fun openSearch() {
        searchJob?.cancel()
        _state.update {
            it.copy(
                searching = true,
                searchQuery = "",
                searchingInProgress = false,
                searchResults = emptyList(),
                activeSearchIndex = 0,
            )
        }
    }

    fun closeSearch() {
        searchJob?.cancel()
        _state.update {
            it.copy(
                searching = false,
                searchQuery = "",
                searchingInProgress = false,
                searchResults = emptyList(),
                activeSearchIndex = 0,
            )
        }
    }

    fun setSearchQuery(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _state.update {
                it.copy(searchQuery = query, searchingInProgress = false, searchResults = emptyList(), activeSearchIndex = 0)
            }
            return
        }
        _state.update { it.copy(searchQuery = query, searchingInProgress = true) }
        searchJob = viewModelScope.launch {
            delay(300)
            try {
                val results = searchChatMessages(chatId, query)
                _state.update { it.copy(searchingInProgress = false, searchResults = results, activeSearchIndex = 0) }
            } catch (e: AppException) {
                _state.update { it.copy(searchingInProgress = false, error = e.message) }
            }
        }
    }

    fun nextSearchResult() {
        _state.update { state ->
            if (state.searchResults.isEmpty()) state
            else state.copy(activeSearchIndex = (state.activeSearchIndex + 1) % state.searchResults.size)
        }
    }

    fun previousSearchResult() {
        _state.update { state ->
            val size = state.searchResults.size
            if (size == 0) state
            else state.copy(activeSearchIndex = (state.activeSearchIndex - 1 + size) % size)
        }
    }

    fun askClearHistory() = _state.update { it.copy(confirmClearHistory = true) }
    fun dismissClearHistory() = _state.update { it.copy(confirmClearHistory = false) }

    fun confirmClearHistory(forEveryone: Boolean) {
        _state.update { it.copy(confirmClearHistory = false, selectedIds = emptySet(), selectionActions = emptyMap()) }
        launchSafely {
            manageChat.clearHistory(chatId, revoke = forEveryone)
            _state.update { it.copy(messages = emptyList(), reachedStart = true, notice = "Chat cleared") }
        }
    }

    fun askDeleteChat() = _state.update { it.copy(confirmDeleteChat = true) }
    fun dismissDeleteChat() = _state.update { it.copy(confirmDeleteChat = false) }

    fun confirmDeleteChat(forEveryone: Boolean, onDeleted: () -> Unit) {
        val kind = _state.value.chat?.kind
        val leave = kind == ChatKind.Group || kind == ChatKind.Channel
        _state.update { it.copy(confirmDeleteChat = false) }
        launchSafely {
            manageChat.delete(chatId, leave = leave, revoke = forEveryone)
            onDeleted()
        }
    }

    private suspend fun markVisibleRead() {
        val ids = _state.value.messages.asSequence().take(20)
            .filter { !it.isOutgoing && it.id !in alreadyMarked }.map { it.id }.toList()
        if (ids.isEmpty()) return
        try { markRead(chatId, ids); alreadyMarked += ids } catch (_: AppException) { }
    }

    override fun onCleared() {
        // viewModelScope is already cancelled here, so use the application scope.
        appScope.launch { try { openChat.close(chatId) } catch (_: AppException) { } }
    }

}
