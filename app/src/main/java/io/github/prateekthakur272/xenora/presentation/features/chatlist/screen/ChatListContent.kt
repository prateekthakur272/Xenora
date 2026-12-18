package io.github.prateekthakur272.xenora.presentation.features.chatlist.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.Chat
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenu
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenuItem
import io.github.prateekthakur272.xenora.presentation.common.AppPopupMenuSection
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.ListSkeleton
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.SearchEntry
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ChatHistoryConfirmDialog
import io.github.prateekthakur272.xenora.presentation.features.chatlist.composable.ArchivedChatsRow
import io.github.prateekthakur272.xenora.presentation.features.chatlist.composable.ChatFilterTabs
import io.github.prateekthakur272.xenora.presentation.features.chatlist.composable.ChatRow
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.ChatListActions
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.ChatListUiState
import io.github.prateekthakur272.xenora.presentation.navigation.LocalNavBarInset
import io.github.prateekthakur272.xenora.presentation.premium.PremiumGate

/**
 * The chat list drawn from plain data, no ViewModel. A title row, then an always-visible search pill, then folder
 * tabs when there is anything to switch to. The archive is a row at the top of the main list that opens an
 * archive view with its own back arrow; searching covers archived chats too.
 */
@Composable
fun ChatListContent(
    ui: ChatListUiState,
    listState: LazyListState,
    actions: ChatListActions,
    selectedChatId: Long? = null,
    modifier: Modifier = Modifier,
    /** The + button at the end of the title row. Hidden when something else on screen already offers it. */
    showNewChatButton: Boolean = true,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(listState, ui.chats.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (last >= ui.chats.size - 5) actions.onLoadMore() }
    }
    // A folder can be deleted elsewhere while selected; fall back to All.
    LaunchedEffect(ui.folders, ui.filter) {
        val f = ui.filter
        if (f is ChatFilter.Folder && ui.folders.none { it.id == f.id }) actions.onSelectFilter(ChatFilter.All)
    }
    // Back clears a search first, then leaves the archive (declared last, so it runs first).
    BackHandler(enabled = ui.isArchive) { actions.onSelectFilter(ChatFilter.All) }
    BackHandler(enabled = ui.isSearching) { actions.onQueryChange("") }
    BackHandler(enabled = ui.selecting) { actions.onClearSelection() }

    // Collapsing header: scrolling the list first collapses the search pill (the list holds still meanwhile), and a
    // search button grows in beside the title; scrolling back to the top reverses it. [collapse] is in pixels.
    val maxCollapsePx = with(LocalDensity.current) { 68.dp.toPx() }
    var collapse by remember { mutableFloatStateOf(if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) maxCollapsePx else 0f) }
    val headerScroll = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f) return Offset.Zero
                val next = (collapse - available.y).coerceAtMost(maxCollapsePx)
                val used = next - collapse
                collapse = next
                return Offset(0f, -used)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f) return Offset.Zero
                val next = (collapse - available.y).coerceAtLeast(0f)
                val used = collapse - next
                collapse = next
                return Offset(0f, used)
            }
        }
    }

    val showArchiveRow = ui.archive != null && ui.filter == ChatFilter.All && !ui.isSearching
    val bottomInset = LocalNavBarInset.current

    PageSurface(MaterialTheme.colorScheme.background, modifier) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().nestedScroll(headerScroll)) {
            if (ui.selecting) {
                SelectionBar(ui, actions, onDelete = { confirmDelete = true })
            } else {
                CollapsingSearchHeader(
                    collapse = { collapse / maxCollapsePx },
                    // Where the pill lands when collapsed: left of the + button (or at the edge when there is none).
                    endInset = 12.dp + if (!ui.isArchive && showNewChatButton) 48.dp else 0.dp,
                    onSearch = actions.onOpenSearch,
                    title = {
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (ui.isArchive) {
                        IconButton(onClick = { actions.onSelectFilter(ChatFilter.All) }) { Icon(AppIcons.Back, "Back") }
                        Text("Archived chats", Modifier.padding(start = 4.dp).weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text(
                            "Xenora", Modifier.padding(start = 4.dp).weight(1f),
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                        )
                        PremiumGate { Text("★ Premium", Modifier.padding(end = 4.dp), color = MaterialTheme.colorScheme.primary) }
                        // New message: pick someone to chat with.
                        if (showNewChatButton) FilledTonalIconButton(
                            onClick = actions.onNewChat,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        ) { Icon(AppIcons.NewChat, "New message") }
                    }
                }
                    },
                )
            }
            // Tabs show when there is anything to switch to, and not inside the archive or while searching.
            if (!ui.isSearching && !ui.isArchive && (ui.categories.isNotEmpty() || ui.folders.isNotEmpty())) {
                ChatFilterTabs(ui.filter, ui.categories, ui.folders, actions.onSelectFilter)
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    ui.loading -> ListSkeleton(showTimestamp = true)
                    ui.chats.isEmpty() && !showArchiveRow -> when {
                        ui.error != null ->
                            EmptyState(Illustration.Error, "Couldn't load chats", subtitle = ui.error, actionLabel = "Try again", onAction = actions.onRetry)
                        ui.isSearching ->
                            EmptyState(Illustration.NoResults, "No chats found", subtitle = "Nothing matches \"${ui.query.trim()}\".")
                        ui.isArchive ->
                            EmptyState(
                                Illustration.NoChats, "Archive is empty", subtitle = "Archived chats will be kept here.",
                                secondaryLabel = "Back to chats", onSecondary = { actions.onSelectFilter(ChatFilter.All) },
                            )
                        ui.filter is ChatFilter.Folder ->
                            EmptyState(
                                Illustration.NoChats, "This folder is empty", subtitle = "Chats added to the folder will show up here.",
                                secondaryLabel = "Show all chats", onSecondary = { actions.onSelectFilter(ChatFilter.All) },
                            )
                        else ->
                            EmptyState(
                                Illustration.NoChats, "No chats yet", subtitle = "Conversations you start or join will show up here.",
                                actionLabel = "Start a chat", actionIcon = AppIcons.Add, onAction = actions.onNewChat,
                            )
                    }
                    else -> LazyColumn(state = listState, contentPadding = PaddingValues(top = 4.dp, bottom = bottomInset + 88.dp)) {
                        if (showArchiveRow) {
                            item(key = "archive") { ArchivedChatsRow(ui.archive!!) { actions.onSelectFilter(ChatFilter.Archive) } }
                        }
                        items(ui.chats, key = { it.id }) { chat ->
                            ChatRow(
                                chat,
                                selected = chat.id == selectedChatId && !ui.selecting,
                                onClick = { if (ui.selecting) actions.onToggleSelect(chat.id) else actions.onOpenChat(chat.id) },
                                archived = ui.isSearching && chat.id in ui.archivedIds,
                                onLongClick = { actions.onToggleSelect(chat.id) },
                                checked = chat.id in ui.selectedIds,
                            )
                        }
                    }
                }
            }
        }

    }
    }

    if (confirmDelete) {
        val chats = ui.selectedChats
        val single = chats.singleOrNull()
        val onlyGroups = chats.isNotEmpty() && chats.all { it.kind == ChatKind.Group || it.kind == ChatKind.Channel }
        val canDeleteForEveryone = chats.any { it.kind != ChatKind.Group && it.kind != ChatKind.Channel && it.canDeleteForEveryone }
        ChatHistoryConfirmDialog(
            title = if (single != null) (if (onlyGroups) "Leave ${single.title}?" else "Delete chat with ${single.title}?") else "Delete ${chats.size} chats?",
            message = if (onlyGroups) {
                "You'll stop receiving messages from them and they will be removed from your list."
            } else {
                "They will be removed from your list and cleared on this account."
            },
            confirmLabel = if (onlyGroups) "Leave" else "Delete",
            canDeleteForEveryone = canDeleteForEveryone,
            revokeLabel = if (single != null) "Also delete for ${single.title}" else "Also delete for them",
            onConfirm = { forEveryone ->
                actions.onDelete(forEveryone)
                confirmDelete = false
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/**
 * The header while chats are selected: a close button, how many are selected, quick actions (pin, mute, archive) and a
 * 3-dot menu for the rest (mark as read / unread, delete). Wording follows the selection: it offers Unpin only when
 * every selected chat is pinned, and so on.
 */
@Composable
private fun SelectionBar(ui: ChatListUiState, actions: ChatListActions, onDelete: () -> Unit) {
    val chats = ui.selectedChats
    var more by remember { mutableStateOf(false) }
    val allPinned = chats.isNotEmpty() && chats.all { it.isPinned }
    val allMuted = chats.isNotEmpty() && chats.all { it.isMuted }
    val allArchived = chats.isNotEmpty() && chats.all { ui.inArchive(it) }
    val anyUnread = chats.any { it.unreadCount > 0 }
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = actions.onClearSelection) { Icon(AppIcons.Close, "Cancel selection") }
        Text("${ui.selectedIds.size}", Modifier.padding(start = 4.dp).weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = { actions.onPin(!allPinned) }) { Icon(AppIcons.Pin, if (allPinned) "Unpin" else "Pin") }
        if (chats.any { !it.isBot }) IconButton(onClick = { actions.onMute(!allMuted) }) {
            Icon(if (allMuted) AppIcons.Bell else AppIcons.BellOff, if (allMuted) "Unmute" else "Mute")
        }
        IconButton(onClick = { actions.onArchive(!allArchived) }) {
            Icon(if (allArchived) AppIcons.Unarchive else AppIcons.Archive, if (allArchived) "Unarchive" else "Archive")
        }
        Box {
            IconButton(onClick = { more = true }) { Icon(AppIcons.More, "More") }
            AppPopupMenu(expanded = more, onDismissRequest = { more = false }) {
                AppPopupMenuSection {
                    AppPopupMenuItem(
                        text = if (anyUnread) "Mark as read" else "Mark as unread",
                        icon = if (anyUnread) AppIcons.MarkRead else AppIcons.MarkUnread,
                        onClick = { more = false; actions.onMarkRead(anyUnread) },
                    )
                }
                AppPopupMenuSection {
                    AppPopupMenuItem(
                        text = "Delete",
                        icon = AppIcons.Delete,
                        destructive = true,
                        onClick = { more = false; onDelete() },
                    )
                }
            }
        }
    }
}

/**
 * The title row with the search pill under it, which collapses into a round search button as [collapse] goes from 0
 * to 1: the pill narrows toward the right, shortens, rises into the title row and ends up beside the + button, with
 * its "Search" label fading out on the way. Sizes and positions are set in the layout phase, so scrolling does not
 * recompose anything.
 */
@Composable
private fun CollapsingSearchHeader(collapse: () -> Float, endInset: Dp, onSearch: () -> Unit, title: @Composable () -> Unit) {
    Layout(content = { title(); SearchMorph(collapse, onSearch) }) { measurables, constraints ->
        val f = collapse().coerceIn(0f, 1f)
        val w = constraints.maxWidth
        val titleRow = measurables[0].measure(constraints.copy(minHeight = 0))
        fun lerp(a: Int, b: Int) = (a + (b - a) * f).roundToInt()
        val pillW = lerp(w - 32.dp.roundToPx(), 40.dp.roundToPx())
        val pillH = lerp(52.dp.roundToPx(), 40.dp.roundToPx())
        val pill = measurables[1].measure(Constraints.fixed(pillW, pillH))
        // 8dp above and below the expanded pill; the title row's 12dp top padding plus the 4dp inset of the + circle in its 48dp touch target put the button at y = 16dp.
        val height = titleRow.height + ((1f - f) * 68.dp.toPx()).roundToInt()
        layout(w, height) {
            titleRow.place(0, 0)
            // Collapsed it is a 40dp circle, the same size as the + button's circle, 8dp to its left and level with it.
            pill.place(lerp(16.dp.roundToPx(), w - endInset.roundToPx() - 40.dp.roundToPx() - 4.dp.roundToPx()), lerp(titleRow.height + 8.dp.roundToPx(), 16.dp.roundToPx()))
        }
    }
}

@Composable
private fun SearchMorph(collapse: () -> Float, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
            Row(
                Modifier.offset { IntOffset(((1f - collapse()) * 8.dp.toPx()).roundToInt(), 0) }.padding(start = 8.dp).wrapContentWidth(Alignment.Start, unbounded = true),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Search, "Search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Search", Modifier.padding(start = 16.dp).graphicsLayer { alpha = (1f - collapse() * 2.2f).coerceIn(0f, 1f) },
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, maxLines = 1,
                )
            }
        }
    }
}
