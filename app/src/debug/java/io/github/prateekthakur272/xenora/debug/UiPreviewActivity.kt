package io.github.prateekthakur272.xenora.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import io.github.prateekthakur272.xenora.presentation.features.search.state.SearchUiState
import io.github.prateekthakur272.xenora.presentation.features.search.state.SearchActions
import io.github.prateekthakur272.xenora.presentation.features.search.screen.SearchContent
import io.github.prateekthakur272.xenora.domain.model.MessageHit
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.domain.model.ChatFolder
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageActions
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.Reply
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.model.UserStatus
import io.github.prateekthakur272.xenora.presentation.features.chat.screen.ChatContent
import io.github.prateekthakur272.xenora.presentation.features.chat.state.ChatActions
import io.github.prateekthakur272.xenora.presentation.features.chat.state.ChatUiState
import io.github.prateekthakur272.xenora.presentation.features.chatlist.screen.ChatListContent
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.ChatListActions
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.ChatListUiState
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.categorize
import io.github.prateekthakur272.xenora.presentation.features.chatlist.state.summarizeArchive
import io.github.prateekthakur272.xenora.domain.model.CallEndReason
import io.github.prateekthakur272.xenora.domain.model.CallRecord
import io.github.prateekthakur272.xenora.presentation.features.calls.screen.CallsContent
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsActions
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsFilter
import io.github.prateekthakur272.xenora.presentation.features.calls.state.CallsUiState
import io.github.prateekthakur272.xenora.presentation.features.contacts.screen.ContactsContent
import io.github.prateekthakur272.xenora.presentation.features.contacts.state.ContactsActions
import io.github.prateekthakur272.xenora.presentation.features.contacts.state.ContactsUiState
import io.github.prateekthakur272.xenora.presentation.features.profile.screen.MyProfileContent
import io.github.prateekthakur272.xenora.presentation.features.profile.screen.UserProfileContent
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileActions
import io.github.prateekthakur272.xenora.presentation.features.profile.state.MyProfileUiState
import io.github.prateekthakur272.xenora.presentation.features.profile.state.UserProfileActions
import io.github.prateekthakur272.xenora.presentation.features.profile.state.UserProfileUiState
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.SettingsContent
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.SettingsRows
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsActions
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsUiState
import io.github.prateekthakur272.xenora.presentation.navigation.LocalNavBarInset
import io.github.prateekthakur272.xenora.presentation.navigation.MainBottomBar
import io.github.prateekthakur272.xenora.presentation.navigation.MainTab
import io.github.prateekthakur272.xenora.presentation.navigation.NavBarHeight
import io.github.prateekthakur272.xenora.presentation.theme.XenoraTheme

/**
 * Debug-only. Draws the chat UI from sample data so it can be checked without logging in:
 *   adb shell am start -n io.github.prateekthakur272.xenora/.debug.UiPreviewActivity \
 *       --es screen chat|group|list|loading|empty --ez dark true --ez menu true --ez reply true
 */
class UiPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val screen = intent.getStringExtra("screen") ?: "chat"
        val dark = intent.getBooleanExtra("dark", false)
        val menu = intent.getBooleanExtra("menu", false)
        val reply = intent.getBooleanExtra("reply", false)
        setContent {
            XenoraTheme(darkTheme = dark) {
                when (screen) {
                    "list", "list-archive", "list-search", "list-plain", "list-select" -> ChatListSample(screen)
                    "tablet" -> androidx.compose.foundation.layout.Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        androidx.compose.foundation.layout.Box(Modifier.width(380.dp)) { ChatListSample("list") }
                        androidx.compose.material3.VerticalDivider()
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { ChatContent(ChatUiState(chat = privateChat, messages = privateMessages(), loading = false), ChatActions(), showBack = false) }
                    }
                    "tablet-settings", "tablet-me" -> androidx.compose.foundation.layout.Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        androidx.compose.foundation.layout.Box(Modifier.width(380.dp)) {
                            if (screen == "tablet-settings") WithBar(MainTab.Profile) { SettingsContent(SettingsUiState(), SettingsActions()) }
                            else WithBar(MainTab.Profile) { MyProfileContent(MyProfileUiState(profile = meProfile, loading = false), MyProfileActions()) }
                        }
                        androidx.compose.material3.VerticalDivider()
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { EmptyState(Illustration.SelectChat, "Select a chat", subtitle = "Open the Chats tab and pick a conversation.") }
                    }
                    "search", "search-empty" -> SearchContent(
                        if (screen == "search-empty") SearchUiState()
                        else SearchUiState(
                            query = "tre",
                            chats = listOf(chats[5], chats[3].copy(title = "Trekking India", lastMessagePreview = "Permit dates announced")),
                            contacts = listOf(UserProfile(7, "Treena", "Cole", "treena_c", null, null, null, UserStatus.Recently)),
                            messages = listOf(
                                MessageHit(6, 1L, "Weekend Trek Crew", null, "Meera", "Bring the trek poles, the trail is steep after the bridge near the village", ago(90), ),
                                MessageHit(1, 2L, "Aarav Sharma", null, "You", "Did you see the new trail they opened near the lake?", ago(60 * 30)),
                            ),
                        ),
                        SearchActions(),
                    )
                    "empty-demo" -> androidx.compose.foundation.layout.Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                        Box(Modifier.weight(1f)) { EmptyState(Illustration.NoMessages, "No Messages", subtitle = "Say hello to start the conversation.", actionLabel = "Go Back", onAction = {}) }
                        Box(Modifier.weight(1f)) { EmptyState(Illustration.NoChats, "No chats yet", subtitle = "Conversations you start or join will show up here.", actionLabel = "Start a chat", actionIcon = io.github.prateekthakur272.xenora.presentation.common.AppIcons.Add, onAction = {}) }
                        Box(Modifier.weight(1f)) { EmptyState(Illustration.NoResults, "Nothing found", subtitle = "No results for \"tre\".", actionLabel = "Clear search", onAction = {}) }
                    }
                    "icon" -> androidx.compose.foundation.layout.Row(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF2B2F36)), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        val shapes = listOf(androidx.compose.foundation.shape.RoundedCornerShape(30.dp), androidx.compose.foundation.shape.CircleShape, androidx.compose.foundation.shape.RoundedCornerShape(48.dp))
                        shapes.forEach { sh ->
                            Box(Modifier.size(220.dp).clip(sh)) {
                                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(io.github.prateekthakur272.xenora.R.drawable.ic_launcher_background), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.FillBounds)
                                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(io.github.prateekthakur272.xenora.R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.FillBounds)
                            }
                        }
                        Box(Modifier.size(220.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color(0xFFD6E3FF)), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(io.github.prateekthakur272.xenora.R.drawable.ic_launcher_monochrome), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.FillBounds, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color(0xFF001B3E)))
                        }
                    }
                    "action-icons" -> androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(18.dp)) {
                        val all = listOf<Pair<String, androidx.compose.ui.graphics.vector.ImageVector>>("Back" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Back, "More" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.More, "Search" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Search, "Close" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Close, "Check" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Check, "DropDown" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.DropDown, "ArrowDown" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.ArrowDown, "Add" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Add, "Chats" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Chats, "ChatsSelected" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.ChatsSelected, "Contacts" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Contacts, "ContactsSelected" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.ContactsSelected, "Settings" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Settings, "SettingsSelected" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.SettingsSelected, "Edit" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Edit, "Delete" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Delete, "Send" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Send, "Reply" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Reply, "Copy" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Copy, "Attach" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Attach, "Camera" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Camera, "LogOut" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.LogOut, "Bell" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Bell, "BellOff" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.BellOff, "Archive" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Archive, "Unarchive" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Unarchive, "MarkRead" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.MarkRead, "MarkUnread" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.MarkUnread, "Pin" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Pin, "Info" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Info, "Star" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Star, "Forward" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Forward, "Share" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Share, "Unmute" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Unmute, "Mute" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Mute, "Mic" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Mic, "MicOff" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.MicOff, "Emoji" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Emoji, "Image" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Image, "File" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.File, "Phone" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Phone, "Video" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Video, "Link" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Link, "Download" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Download, "Upload" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Upload, "Block" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Block, "Flag" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Flag, "Location" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Location, "CheckCircle" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.CheckCircle, "Clock" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Clock, "Lock" to io.github.prateekthakur272.xenora.presentation.common.AppIcons.Lock)
                        all.chunked(9).forEach { row ->
                            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                                row.forEach { (n, icon) ->
                                    androidx.compose.foundation.layout.Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, modifier = Modifier.width(110.dp)) {
                                        androidx.compose.material3.Icon(icon, n, Modifier.size(44.dp))
                                        androidx.compose.material3.Text(n, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    "gallery" -> androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp)) {
                        listOf(
                            listOf(Illustration.NoMessages, Illustration.NoChats, Illustration.NoContacts, Illustration.NoResults),
                            listOf(Illustration.Offline, Illustration.Error, Illustration.SelectChat, Illustration.Welcome),
                        ).forEach { row ->
                            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                                row.forEach { io.github.prateekthakur272.xenora.presentation.common.IllustrationImage(it, size = 200.dp) }
                            }
                        }
                    }
                    "contacts" -> WithBar(MainTab.Contacts) { ContactsContent(ContactsUiState(contacts = contacts, totalCount = contacts.size, loading = false), ContactsActions()) }
                    "settings" -> WithBar(MainTab.Profile) { SettingsContent(SettingsUiState(), SettingsActions()) }
                    "profile" -> UserProfileContent(UserProfileUiState(profile = aarav, loading = false), UserProfileActions())
                    "profile-bot" -> UserProfileContent(UserProfileUiState(profile = botProfile, loading = false), UserProfileActions())
                    "me" -> WithBar(MainTab.Profile) {
                        MyProfileContent(MyProfileUiState(profile = meProfile, loading = false, confirmLogout = menu), MyProfileActions()) {
                            SettingsRows("System", null, SettingsActions())
                        }
                    }
                    "calls", "calls-missed" -> WithBar(MainTab.Calls) {
                        val missedOnly = screen == "calls-missed"
                        CallsContent(
                            CallsUiState(
                                calls = if (missedOnly) sampleCalls.filter { it.isMissed } else sampleCalls,
                                filter = if (missedOnly) CallsFilter.Missed else CallsFilter.All,
                                loading = false,
                            ),
                            CallsActions(),
                        )
                    }
                    "me-edit" -> MyProfileContent(MyProfileUiState(profile = meProfile, loading = false, editing = true, error = if (reply) "That username is already taken." else null), MyProfileActions())
                    "loading" -> ChatContent(ChatUiState(chat = privateChat, loading = true), ChatActions())
                    "empty" -> ChatContent(ChatUiState(chat = privateChat, loading = false), ChatActions())
                    "attach" -> {
                        ChatContent(ChatUiState(chat = privateChat, messages = privateMessages(), loading = false), ChatActions())
                        io.github.prateekthakur272.xenora.presentation.features.chat.composable.AttachmentSheet(onPick = {}, onDismiss = {})
                    }
                    "group" -> ChatContent(ChatUiState(chat = groupChat, messages = groupMessages(), loading = false), ChatActions())
                    else -> {
                        val msgs = privateMessages()
                        ChatContent(
                            ChatUiState(
                                chat = privateChat, messages = msgs, loading = false,
                                selectedIds = if (menu) setOf(msgs[3].id) else emptySet(),
                                selectionActions = if (menu) mapOf(msgs[3].id to MessageActions(true, true, true, true, true)) else emptyMap(),
                                replyingTo = if (reply) msgs[1] else null,
                            ),
                            ChatActions(),
                        )
                    }
                }
            }
        }
    }
}

private val now = (System.currentTimeMillis() / 1000).toInt()
private fun ago(minutes: Int) = now - minutes * 60

private val aarav = UserProfile(
    1, "Aarav", "Sharma", "aarav_s", "+91 98765 43210", "Hiking, coffee and bad puns. Ask me about the ridge trail.",
    null, UserStatus.Offline(ago(95)), isContact = true, commonGroups = 2,
)
private val botProfile = UserProfile(8, "BotFather", "", "BotFather", null, "BotFather is the one bot to rule them all. Use it to create new bot accounts and manage your existing bots.", null, UserStatus.LongAgo, isVerified = true, isBot = true)
private fun sampleCall(id: Long, name: String, outgoing: Boolean, video: Boolean, reason: CallEndReason, seconds: Int, minutesAgo: Int) =
    CallRecord(id, id, name, null, outgoing, MessageContent.Call(video, reason, seconds), ago(minutesAgo))

private val sampleCalls = listOf(
    sampleCall(1, "Aarav Sharma", false, false, CallEndReason.Missed, 0, 12),
    sampleCall(2, "Anchal", true, true, CallEndReason.Completed, 754, 95),
    sampleCall(3, "Abhishek Dinkar", false, false, CallEndReason.Completed, 185, 60 * 7),
    sampleCall(4, "Ajay Chouhan", true, false, CallEndReason.Missed, 0, 60 * 26),
    sampleCall(5, "Aarav Sharma", false, true, CallEndReason.Missed, 0, 60 * 50),
    sampleCall(6, "Anchal", false, false, CallEndReason.Declined, 0, 60 * 74),
)

private val meProfile = UserProfile(99, "Prateek", "Thakur", null, "+91 90000 12345", null, null, UserStatus.Online, isSelf = true)


private val privateChat = Chat(1, "Aarav Sharma", ChatKind.Private, "", 0, 0, false, false, activity = null)
private val groupChat = Chat(2, "Weekend Trek Crew", ChatKind.Group, "", 0, 0, false, false, activity = "Meera is typing…")

private fun text(id: Long, minAgo: Int, out: Boolean, body: String, who: String? = null, status: DeliveryStatus = DeliveryStatus.Read,
                 edited: Boolean = false, reply: Reply? = null) =
    Message(id, 1, who, out, ago(minAgo), MessageContent.Text(body), status, isEdited = edited, replyTo = reply)

/** Newest first. */
private fun privateMessages(): List<Message> = listOf(
    text(12, 1, true, "On my way 🚀", status = DeliveryStatus.Sending),
    text(11, 3, false, "Perfect, see you at the station then", reply = Reply(9, "You", "I'll bring the tickets, and the snacks obviously")),
    text(10, 4, true, "😂😂", status = DeliveryStatus.Sent),
    text(9, 6, true, "I'll bring the tickets, and the snacks obviously", edited = true),
    text(8, 7, true, "Also check the weather before we leave"),
    Message(7, 1, null, false, ago(30), MessageContent.Unsupported("Voice message"), DeliveryStatus.Sent),
    text(6, 33, false, "Did you see the new trail they opened near the lake? It's supposedly much quieter than the main one and the view from the top is unreal."),
    text(5, 34, false, "Morning!"),
    text(4, 60 * 26, true, "Booked it. Friday 7:30 works for everyone.", status = DeliveryStatus.Failed),
    text(3, 60 * 26 + 2, true, "Sounds good?"),
    text(2, 60 * 27, false, "Let's do the long route this time"),
    text(1, 60 * 27 + 1, false, "Hey! Are we still on for the weekend?"),
)

private fun groupMessages(): List<Message> = listOf(
    text(9, 2, false, "I can carry the tent if someone takes the stove", who = "Meera"),
    text(8, 3, false, "Count me in 🙌", who = "Rohan"),
    text(7, 3, false, "What time are we meeting?", who = "Rohan"),
    text(6, 5, true, "Meeting at 6:45 by the south gate. Don't be late!", status = DeliveryStatus.Read),
    text(5, 12, false, "Who's driving?", who = "Meera"),
    text(4, 40, false, "Just checked: forecast says clear skies all weekend", who = "Ishaan"),
)

private val chats = listOf(
    Chat(1, "Victoria", ChatKind.Private, "Yes, they are necessary", ago(4), 0, true, false, null, lastMessageStatus = DeliveryStatus.Read),
    Chat(2, "Telegram Support", ChatKind.Private, "New Login Detected", ago(8), 1, false, false, null, isVerified = true),
    Chat(3, "Eliza", ChatKind.Private, "Okay", ago(50), 0, false, false, null, lastMessageStatus = DeliveryStatus.Sent),
    Chat(4, "Telegram Contests", ChatKind.Channel, "Clarifications for participants of the contest", ago(120), 0, false, false, null, isVerified = true),
    Chat(5, "Albert Flores", ChatKind.Private, "Bye", ago(60 * 20), 0, false, false, null, lastMessageStatus = DeliveryStatus.Sending),
    Chat(6, "Weekend Trek Crew", ChatKind.Group, "Meera is typing…", ago(60 * 22), 14, false, false, "Meera is typing…"),
    Chat(7, "Design Team", ChatKind.Group, "Updated the onboarding flow, please review before standup tomorrow", ago(60 * 40), 128, false, true, null),
    Chat(8, "BotFather", ChatKind.Private, "I can help you create and manage Telegram bots.", ago(60 * 70), 0, false, false, null, isVerified = true, isBot = true),
    Chat(9, "Kristin", ChatKind.Private, "Thanks 🙏", ago(60 * 90), 0, false, false, null, lastMessageStatus = DeliveryStatus.Failed),
)

@androidx.compose.runtime.Composable
private fun ChatListSample(screen: String, bar: Boolean = true) {
    val folders = if (screen == "list" || screen == "list-archive" || screen == "list-select") listOf(ChatFolder(1, "Personal"), ChatFolder(2, "Work")) else emptyList()
    val archiveChats = listOf(
        Chat(10, "Old College Friends", ChatKind.Group, "", 0, 0, false, true, null),
        Chat(11, "Landlord", ChatKind.Private, "", 0, 3, false, true, null),
        Chat(12, "Gym Updates", ChatKind.Channel, "", 0, 7, false, true, null),
        Chat(13, "Trek Crew 2023", ChatKind.Group, "", 0, 0, false, true, null),
    )
    val ui = when (screen) {
        "list-archive" -> ChatListUiState(
            chats = archiveChats.map { it.copy(lastMessagePreview = "Last message in ${it.title}", lastMessageDate = ago(60 * 24 * 9)) },
            folders = folders, filter = ChatFilter.Archive, loading = false,
            archive = summarizeArchive(archiveChats), archivedIds = archiveChats.map { it.id }.toSet(),
        )
        "list-search" -> ChatListUiState(
            chats = listOf(chats[1], archiveChats[3].copy(lastMessagePreview = "See you on the ridge", lastMessageDate = ago(60 * 24 * 40))),
            folders = folders, query = "trek", loading = false,
            archive = summarizeArchive(archiveChats), archivedIds = archiveChats.map { it.id }.toSet(),
        )
        "list-select" -> ChatListUiState(chats = chats, folders = folders, loading = false, archive = summarizeArchive(archiveChats), categories = categorize(chats), selectedIds = setOf(2L, 3L))
        else -> ChatListUiState(chats = chats, folders = folders, loading = false, archive = summarizeArchive(archiveChats), categories = categorize(chats))
    }
    val body: @androidx.compose.runtime.Composable () -> Unit = {
        ChatListContent(
            ui = ui,
            listState = androidx.compose.foundation.lazy.rememberLazyListState(),
            actions = ChatListActions(), selectedChatId = null, showNewChatButton = true,
        )
    }
    if (bar) WithBar(MainTab.Chats, body) else body()
}

/** Shows [content] with the floating bar over it, as the signed-in app does on a phone. */
@androidx.compose.runtime.Composable
private fun WithBar(tab: MainTab, content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        androidx.compose.runtime.CompositionLocalProvider(LocalNavBarInset provides NavBarHeight) { content() }
        MainBottomBar(tab, null, "P", {}, Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth())
    }
}

private val contacts = listOf(
    UserProfile(1, "Abhishek", "Dinkar", "abhishek_d", null, null, null, UserStatus.Recently),
    UserProfile(2, "Ajay", "Chouhan", null, null, null, null, UserStatus.Recently),
    UserProfile(3, "Anchal", "", null, null, null, null, UserStatus.Offline(ago(40))),
    UserProfile(4, "Harshita", "Rawat", null, null, null, null, UserStatus.Online),
    UserProfile(5, "Meera", "Iyer", "meera", null, null, null, UserStatus.LastWeek, isVerified = true),
)
