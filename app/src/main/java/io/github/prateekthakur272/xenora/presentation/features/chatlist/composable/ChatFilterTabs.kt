package io.github.prateekthakur272.xenora.presentation.features.chatlist.composable

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.domain.model.ChatFolder
import io.github.prateekthakur272.xenora.presentation.common.greyPageCardColor
import io.github.prateekthakur272.xenora.presentation.common.greyPageColor
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.CategoryCount

/**
 * "All", then Groups / Channels / Bots (only the ones that have chats, each with its unread count), then the
 * user's folders, as a row of pill chips that scrolls sideways: the selected chip is filled with the brand colour,
 * the rest are quiet grey. The archive is not a tab: it has its own row at the top of the list.
 */
@Composable
internal fun ChatFilterTabs(
    selected: ChatFilter,
    categories: List<CategoryCount>,
    folders: List<ChatFolder>,
    onSelect: (ChatFilter) -> Unit,
) {
    class TabSpec(val filter: ChatFilter, val title: String, val unread: Int = 0)
    val tabs = listOf(TabSpec(ChatFilter.All, "All")) +
        categories.map { TabSpec(it.filter, it.filter.label(), it.unreadChats) } +
        folders.map { TabSpec(ChatFilter.Folder(it.id), it.title) }
    val index = tabs.indexOfFirst { it.filter == selected }.coerceAtLeast(0)
    val listState = rememberLazyListState()
    // Keep the selected chip in view when it changes (or a folder appears).
    LaunchedEffect(index) { listState.animateScrollToItem((index - 1).coerceAtLeast(0)) }
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(tabs, key = { it.filter.toString() }) { tab -> FilterChip(tab.title, tab.unread, tab.filter == selected) { onSelect(tab.filter) } }
    }
}

@Composable
internal fun FilterChip(title: String, unread: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) colors.primary else if (colors.background.luminance() < 0.5f) greyPageCardColor() else greyPageColor(), label = "chip-bg")
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, label = "chip-fg")
    Surface(onClick = onClick, shape = CircleShape, color = container, contentColor = content) {
        Row(Modifier.height(36.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, maxLines = 1, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
            if (unread > 0) {
                // On the selected chip the count is a light pill; on the others it is the brand colour.
                Surface(shape = CircleShape, color = if (selected) colors.onPrimary.copy(alpha = 0.22f) else colors.primary) {
                    Text(
                        if (unread > 99) "99+" else unread.toString(),
                        Modifier.widthIn(min = 18.dp).padding(horizontal = 6.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                        color = colors.onPrimary, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private fun ChatFilter.label(): String = when (this) {
    ChatFilter.Groups -> "Groups"
    ChatFilter.Channels -> "Channels"
    ChatFilter.Bots -> "Bots"
    else -> ""
}
