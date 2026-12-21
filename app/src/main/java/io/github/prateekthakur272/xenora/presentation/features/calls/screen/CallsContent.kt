package io.github.prateekthakur272.xenora.presentation.features.calls.screen

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.CallRecord
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.ListSkeleton
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.formatChatTime
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsActions
import io.github.prateekthakur272.xenora.presentation.features.chatlist.composable.FilterChip
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsFilter
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsUiState
import io.github.prateekthakur272.xenora.presentation.media.Avatar
import io.github.prateekthakur272.xenora.presentation.navigation.LocalNavBarInset

/** The call history: a title, All / Missed filter, then calls newest first. Drawn from plain data. */
@Composable
fun CallsContent(ui: CallsUiState, actions: CallsActions, modifier: Modifier = Modifier) {
    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Text(
                "Calls", Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
            )
            // Same pill chips as the chat list's filters.
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CallsFilter.entries.forEach { f ->
                    FilterChip(f.name, unread = 0, selected = ui.filter == f) { actions.onFilter(f) }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    ui.loading -> ListSkeleton(avatarSize = 52.dp)
                    ui.error != null && ui.calls.isEmpty() ->
                        EmptyState(
                            Illustration.Error, "Couldn't load calls", subtitle = ui.error,
                            actionLabel = "Try again", onAction = actions.onRetry,
                        )
                    ui.calls.isEmpty() -> EmptyState(
                        Illustration.NoMessages,
                        if (ui.filter == CallsFilter.Missed) "No missed calls" else "No calls yet",
                        subtitle = if (ui.filter == CallsFilter.Missed) "Calls you miss will show up here." else "Your voice and video calls will show up here.",
                    )
                    else -> CallList(ui, actions)
                }
            }
        }
    }
}

@Composable
private fun CallList(ui: CallsUiState, actions: CallsActions) {
    val listState = rememberLazyListState()
    // Ask for the next page when the last few rows come into view.
    LaunchedEffect(listState, ui.calls.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (last >= ui.calls.size - 5) actions.onLoadMore() }
    }
    LazyColumn(state = listState, contentPadding = PaddingValues(top = 4.dp, bottom = LocalNavBarInset.current + 8.dp)) {
        items(ui.calls, key = { "${it.chatId}:${it.messageId}" }) { c -> CallRow(c, actions) }
        if (ui.loadingMore) item(key = "more") {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { AppLoader(size = 24.dp, strokeWidth = 2.dp) }
        }
    }
}

@Composable
private fun CallRow(c: CallRecord, actions: CallsActions) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable { actions.onOpenChat(c.chatId) }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(c.avatarFileId, c.name, 52.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                c.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                color = if (c.isMissed) colors.error else colors.onSurface,
            )
            Text(
                c.call.subtitle(c.isOutgoing), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = if (c.isMissed) colors.error else colors.onSurfaceVariant,
            )
        }
        Text(formatChatTime(c.date), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Icon(
            if (c.call.isVideo) AppIcons.Video else AppIcons.Phone, if (c.call.isVideo) "Video call" else "Voice call",
            Modifier.size(22.dp), tint = colors.primary,
        )
    }
}
