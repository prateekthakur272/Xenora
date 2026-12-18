package io.github.prateekthakur272.xenora.presentation.features.chatlist.viewmodel

import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.ChatFolder
import io.github.prateekthakur272.xenora.domain.usecase.LoadMoreChats
import io.github.prateekthakur272.xenora.domain.usecase.ManageChat
import io.github.prateekthakur272.xenora.domain.usecase.ObserveChatFolders
import io.github.prateekthakur272.xenora.domain.usecase.ObserveChats
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.ChatListUiState
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.categorize
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.summarizeArchive
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val observeChats: ObserveChats,
    observeFolders: ObserveChatFolders,
    private val loadMoreChats: LoadMoreChats,
    private val manageChat: ManageChat,
) : ViewModel() {
    private data class Local(val loading: Boolean = true, val error: String? = null)
    private val local = MutableStateFlow(Local())
    private val filter = MutableStateFlow<ChatFilter>(ChatFilter.All)
    private val query = MutableStateFlow("")
    /** Ids picked by press-and-hold. */
    private val selection = MutableStateFlow<Set<Long>>(emptySet())
    /**
     * UI state that must survive the list being re-created: on wide screens the list is shown from two
     * destinations (no chat open / a chat open), and switching chats swaps destinations.
     */
    val listState = LazyListState()

    private val exhausted = HashSet<ChatFilter>()
    private var loadingMore = false

    private val chats = filter.flatMapLatest { observeChats(it) }
    /** Always observed, for the "Archived chats" row and so search can find archived chats. */
    private val archived = observeChats(ChatFilter.Archive)

    private data class Lists(val chats: List<Chat>, val archived: List<Chat>, val folders: List<ChatFolder>, val filter: ChatFilter, val query: String)

    /** The unfiltered main list, for the tab counts. */
    private val main = observeChats(ChatFilter.All)

    val state: StateFlow<ChatListUiState> = combine(combine(chats, archived, observeFolders(), filter, query, ::Lists), main, local, selection) { l, all, loc, picked ->
            val q = l.query.trim()
            val shown = when {
                q.isEmpty() -> l.chats
                // Search covers everything except what is already shown in another folder: the current list and the archive.
                l.filter == ChatFilter.Archive -> l.archived.filter { it.title.contains(q, ignoreCase = true) }
                else -> (l.chats + l.archived).distinctBy { it.id }.filter { it.title.contains(q, ignoreCase = true) }
            }
            ChatListUiState(
                chats = shown, folders = l.folders, filter = l.filter, query = l.query,
                loading = loc.loading && l.chats.isEmpty(), error = loc.error,
                archive = summarizeArchive(l.archived), archivedIds = l.archived.mapTo(HashSet()) { it.id },
                categories = categorize(all),
                selectedIds = picked,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatListUiState())

    init {
        loadMore()
        // Load the first page of the archive so its row can show a count and names.
        viewModelScope.launch { try { loadMoreChats(ChatFilter.Archive) } catch (_: AppException) { } }
    }

    fun select(f: ChatFilter) {
        if (filter.value == f) return
        filter.value = f
        selection.value = emptySet()
        local.value = Local()
        loadMore()
    }

    fun setQuery(q: String) { query.value = q }

    fun retry() { exhausted.remove(filter.value); local.value = Local(); loadMore() }

    fun loadMore() {
        val f = filter.value
        if (f in exhausted || loadingMore) return
        loadingMore = true
        viewModelScope.launch {
            val error = try { if (!loadMoreChats(f)) exhausted += f; null } catch (e: AppException) { e.message }
            loadingMore = false
            if (filter.value == f) local.value = Local(loading = false, error = error)
        }
    }

    // Press-and-hold selection. Telegram pushes each result back as an update, so nothing is changed locally.
    fun toggleSelect(id: Long) { selection.value = selection.value.let { if (id in it) it - id else it + id } }
    fun clearSelection() { selection.value = emptySet() }

    fun pinSelected(pinned: Boolean) = act { s -> s.selectedChats.forEach { manageChat.setPinned(it.id, pinned, s.inArchive(it)) } }
    fun muteSelected(muted: Boolean) = act { s -> s.selectedChats.filter { !it.isBot }.forEach { manageChat.setMuted(it.id, muted) } }
    fun archiveSelected(archived: Boolean) = act { s -> s.selectedChats.forEach { manageChat.setArchived(it.id, archived) } }
    fun markSelectedRead(read: Boolean) = act { s -> s.selectedChats.forEach { if (read) manageChat.markRead(it.id) else manageChat.markUnread(it.id) } }
    fun deleteSelected(forEveryone: Boolean = false) = act { s ->
        s.selectedChats.forEach {
            val leave = it.kind == ChatKind.Group || it.kind == ChatKind.Channel
            manageChat.delete(it.id, leave = leave, revoke = forEveryone && !leave && it.canDeleteForEveryone)
        }
    }

    /** Runs [block] on the current state, then leaves selection mode; a failure becomes the list's error message. */
    private fun act(block: suspend (ChatListUiState) -> Unit) {
        val s = state.value
        selection.value = emptySet()
        viewModelScope.launch {
            try { block(s) } catch (e: AppException) { local.value = local.value.copy(error = e.message) }
        }
    }
}
