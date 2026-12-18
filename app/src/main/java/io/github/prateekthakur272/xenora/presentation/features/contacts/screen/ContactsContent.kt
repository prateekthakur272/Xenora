package io.github.prateekthakur272.xenora.presentation.features.contacts.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.UserStatus
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.ListSkeleton
import io.github.prateekthakur272.xenora.presentation.common.PageSurface
import io.github.prateekthakur272.xenora.presentation.common.SearchPill
import io.github.prateekthakur272.xenora.presentation.common.VerifiedBadge
import io.github.prateekthakur272.xenora.presentation.features.contacts.state.ContactsActions
import io.github.prateekthakur272.xenora.presentation.features.contacts.state.ContactsUiState
import io.github.prateekthakur272.xenora.presentation.features.profile.util.lastSeenText
import io.github.prateekthakur272.xenora.presentation.media.Avatar
import io.github.prateekthakur272.xenora.presentation.navigation.LocalNavBarInset

/** The contacts list: a title, a search pill, then everyone A to Z with when they were last online. Drawn from plain data. */
@Composable
fun ContactsContent(ui: ContactsUiState, actions: ContactsActions, modifier: Modifier = Modifier) {
    PageSurface(MaterialTheme.colorScheme.background, modifier) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            "Contacts", Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
        )
        SearchPill(ui.query, actions.onQueryChange, "Search contacts", Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                ui.loading -> ListSkeleton(avatarSize = 52.dp)
                ui.contacts.isEmpty() && ui.query.isNotBlank() ->
                    EmptyState(
                        Illustration.NoResults, "No contacts found", subtitle = "Nothing matches \"${ui.query.trim()}\".",
                        actionLabel = "Clear search", onAction = { actions.onQueryChange("") },
                    )
                ui.contacts.isEmpty() ->
                    EmptyState(Illustration.NoContacts, "No contacts yet", subtitle = "People you add on Telegram will show up here.")
                else -> LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = LocalNavBarInset.current + 8.dp)) {
                    item(key = "count") {
                        Text(
                            "${ui.totalCount} contact${if (ui.totalCount == 1) "" else "s"}",
                            Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(ui.contacts, key = { it.id }) { c ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable(enabled = !ui.opening) { actions.onOpenContact(c.id) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(c.avatarFileId, c.fullName, 52.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(c.fullName, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    if (c.isVerified) VerifiedBadge()
                                }
                                Text(
                                    if (c.isBot) "bot" else lastSeenText(c.status),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (c.status == UserStatus.Online && !c.isBot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            ui.error?.let { err ->
                Surface(
                    Modifier.align(Alignment.TopCenter).padding(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = MaterialTheme.shapes.large, shadowElevation = 3.dp,
                ) {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(err, Modifier.weight(1f, fill = false))
                        TextButton(onClick = actions.onDismissError) { Text("OK") }
                    }
                }
            }
        }
    }
    }
}
