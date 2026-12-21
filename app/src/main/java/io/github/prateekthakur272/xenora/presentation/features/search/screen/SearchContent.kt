package io.github.prateekthakur272.xenora.presentation.features.search.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.MessageHit
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLinearLoader
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.VerifiedBadge
import io.github.prateekthakur272.xenora.presentation.common.formatChatTime
import io.github.prateekthakur272.xenora.presentation.common.greyPageCardColor
import io.github.prateekthakur272.xenora.presentation.common.greyPageColor
import io.github.prateekthakur272.xenora.presentation.features.chatlist.composable.FilterChip
import io.github.prateekthakur272.xenora.presentation.features.profile.util.lastSeenText
import io.github.prateekthakur272.xenora.presentation.features.search.state.SearchActions
import io.github.prateekthakur272.xenora.presentation.features.search.state.SearchFilter
import io.github.prateekthakur272.xenora.presentation.features.search.state.SearchUiState
import io.github.prateekthakur272.xenora.presentation.features.search.util.highlight
import io.github.prateekthakur272.xenora.presentation.features.search.util.snippet
import io.github.prateekthakur272.xenora.presentation.media.Avatar
import io.github.prateekthakur272.xenora.presentation.navigation.LocalNavBarInset

/**
 * The dedicated search view: a field in a docked bar (focused as soon as it opens), filter chips, and results in
 * sections: chats, contacts you have not chatted with, and messages with the match in bold. Drawn from plain data.
 */
@Composable
fun SearchContent(ui: SearchUiState, actions: SearchActions, modifier: Modifier = Modifier) {
    PageSurface(MaterialTheme.colorScheme.background, modifier) {
        Column(Modifier.fillMaxSize()) {
            SearchBar(ui, actions)
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SearchFilter.entries.toList()) { f -> FilterChip(f.label, 0, ui.filter == f) { actions.onFilter(f) } }
            }
            if (ui.loading) AppLinearLoader(Modifier.fillMaxWidth())
            Box(Modifier.weight(1f).fillMaxWidth()) { Results(ui, actions) }
        }
    }
}

@Composable
private fun SearchBar(ui: SearchUiState, actions: SearchActions) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Surface(Modifier.fillMaxWidth(), color = greyPageCardColor()) {
        Column(Modifier.statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = actions.onBack) { Icon(AppIcons.Back, "Back") }
                Surface(Modifier.weight(1f), shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = greyPageColor()) {
                    Row(Modifier.padding(start = 14.dp, end = 4.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (ui.query.isEmpty()) Text("Search chats, contacts, messages", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), maxLines = 1)
                            BasicTextField(
                                value = ui.query, onValueChange = actions.onQueryChange, singleLine = true,
                                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            )
                        }
                        if (ui.query.isNotEmpty()) IconButton(onClick = { actions.onQueryChange("") }) { Icon(AppIcons.Close, "Clear") }
                    }
                }
                Box(Modifier.padding(end = 8.dp))
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun Results(ui: SearchUiState, actions: SearchActions) {
    val inset = LocalNavBarInset.current
    when {
        !ui.searching -> EmptyState(
            Illustration.NoResults, "Search Xenora", subtitle = "Find chats and contacts by name, and messages by what they say. Narrow it down:",
            suggestions = listOf("Chats", "Contacts", "Messages"),
            onSuggestion = { label -> SearchFilter.entries.firstOrNull { it.label == label }?.let(actions.onFilter) },
        )
        !ui.hasResults && !ui.loading -> EmptyState(
            Illustration.NoResults, "Nothing found", subtitle = ui.error ?: "No results for \"${ui.query.trim()}\".",
            actionLabel = if (ui.error != null) "Dismiss" else "Clear search",
            onAction = if (ui.error != null) actions.onDismissError else { { actions.onQueryChange("") } },
        )
        else -> LazyColumn(contentPadding = PaddingValues(bottom = inset + 8.dp)) {
            if (ui.showChats && ui.chats.isNotEmpty()) {
                item(key = "h-chats") { SectionHeader("Chats") }
                items(ui.chats, key = { "c${it.id}" }) { chat -> ChatResult(chat, ui.query) { actions.onOpenChat(chat.id) } }
            }
            if (ui.showContacts && ui.contactsOnly.isNotEmpty()) {
                item(key = "h-contacts") { SectionHeader("Contacts") }
                items(ui.contactsOnly, key = { "u${it.id}" }) { user -> ContactResult(user, ui.query) { actions.onOpenContact(user.id) } }
            }
            if (ui.showMessages && ui.messages.isNotEmpty()) {
                item(key = "h-messages") { SectionHeader("Messages") }
                items(ui.messages, key = { "m${it.chatId}:${it.messageId}" }) { hit -> MessageResult(hit, ui.query) { actions.onOpenChat(hit.chatId) } }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun ResultRow(
    avatarFileId: Int?, name: String, title: androidx.compose.ui.text.AnnotatedString, subtitle: androidx.compose.ui.text.AnnotatedString,
    trailing: String? = null, verified: Boolean = false, isSavedMessages: Boolean = false, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(avatarFileId, name, 48.dp, isSavedMessages = isSavedMessages)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (verified) VerifiedBadge()
            }
            Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChatResult(chat: Chat, query: String, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val kind = when (chat.kind) { ChatKind.Group -> "Group"; ChatKind.Channel -> "Channel"; ChatKind.Secret -> "Secret chat"; else -> null }
    ResultRow(
        chat.avatarFileId, chat.title, highlight(chat.title, query, accent),
        androidx.compose.ui.text.AnnotatedString(listOfNotNull(kind, chat.lastMessagePreview.takeIf { it.isNotBlank() }).joinToString(" · ")),
        verified = chat.isVerified, isSavedMessages = chat.isSavedMessages, onClick = onClick,
    )
}

@Composable
private fun ContactResult(user: UserProfile, query: String, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    ResultRow(
        user.avatarFileId, user.fullName, highlight(user.fullName, query, accent),
        highlight(user.username?.let { "@$it" } ?: lastSeenText(user.status), query, accent),
        verified = user.isVerified, onClick = onClick,
    )
}

@Composable
private fun MessageResult(hit: MessageHit, query: String, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val body = snippet(hit.text, query)
    ResultRow(
        hit.chatAvatarFileId, hit.chatTitle, androidx.compose.ui.text.AnnotatedString(hit.chatTitle),
        highlight(if (hit.senderName != null) "${hit.senderName}: $body" else body, query, accent),
        trailing = formatChatTime(hit.date), isSavedMessages = hit.isSavedMessages, onClick = onClick,
    )
}
