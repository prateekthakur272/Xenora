package io.github.prateekthakur272.xenora.presentation.features.chat.screen

import io.github.prateekthakur272.xenora.presentation.features.profile.state.ProfileConfirm
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ReportDialog
import io.github.prateekthakur272.xenora.presentation.features.profile.composable.ProfileConfirmDialog
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.SecretChatStage
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.common.formatChatTime
import io.github.prateekthakur272.xenora.presentation.common.greyPageCardColor
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.AutoDeleteTimerDialog
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ChatBackground
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ChatHistoryConfirmDialog
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ChatSearchTopBar
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ChatSelectionTopBar
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ChatSkeleton
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ChatTopBar
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.CloseSecretChatDialog
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.DayHeader
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.DeleteMessageDialog
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.ForwardMessageSheet
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.MessageBubble
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.MessageComposer
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.SecretChatKeyDialog
import io.github.prateekthakur272.xenora.presentation.features.chat.composable.SecretChatStatusBar
import io.github.prateekthakur272.xenora.presentation.features.chat.util.previewOf
import io.github.prateekthakur272.xenora.presentation.features.chat.model.ChatItem
import io.github.prateekthakur272.xenora.presentation.features.chat.model.buildChatItems
import io.github.prateekthakur272.xenora.presentation.features.chat.model.shouldAutoScrollToLatest
import io.github.prateekthakur272.xenora.presentation.features.chat.state.ChatActions
import io.github.prateekthakur272.xenora.presentation.features.chat.state.ChatUiState
import io.github.prateekthakur272.xenora.presentation.features.chat.state.summarizeMessageSelection
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsChevron
import io.github.prateekthakur272.xenora.presentation.media.FullScreenMediaViewer
import io.github.prateekthakur272.xenora.presentation.media.FullScreenPdfViewer
import io.github.prateekthakur272.xenora.presentation.media.LocalFileAccess
import io.github.prateekthakur272.xenora.presentation.media.MediaViewerItem
import io.github.prateekthakur272.xenora.presentation.media.openLocalFileExternally
import kotlinx.coroutines.launch

/** Messages and composer stop growing past this so lines stay readable on tablets and desktop. */
internal val ContentMaxWidth = 840.dp

/** The whole conversation screen drawn from plain data. No ViewModel, so it can be previewed and tested. */
@Composable
fun ChatContent(ui: ChatUiState, actions: ChatActions, showBack: Boolean = true, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val fileAccess = LocalFileAccess.current
    val items = remember(ui.messages) { buildChatItems(ui.messages) }
    val newestMessage = ui.messages.firstOrNull()
    var previousTopMessageId by remember(ui.chat?.id) { mutableStateOf<Long?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var viewerMedia by remember { mutableStateOf<Pair<List<MediaViewerItem>, Int>?>(null) }
    var viewerPdf by remember { mutableStateOf<Message?>(null) }
    val openPhotoGallery: (Message) -> Unit = { tapped ->
        val photoMessages = ui.messages.asReversed().filter { it.content is MessageContent.Photo }
        val gallery = photoMessages.mapNotNull { msg ->
            val content = msg.content as? MessageContent.Photo ?: return@mapNotNull null
            val sender = if (msg.isOutgoing) "You" else msg.senderName ?: ui.chat?.title
            val time = formatChatTime(msg.date)
            MediaViewerItem.Photo(
                fileId = content.fileId,
                thumbnailFileId = content.thumbnailFileId,
                miniThumbnail = content.miniThumbnail,
                title = sender,
                subtitle = time,
                caption = content.caption.takeIf { it.isNotBlank() },
            )
        }
        val startIdx = photoMessages.indexOfFirst { it.id == tapped.id }.coerceAtLeast(0)
        if (gallery.isNotEmpty()) viewerMedia = gallery to startIdx
    }
    val openSingleVideo: (Message) -> Unit = { tapped ->
        val content = tapped.content as? MessageContent.Video
        if (content != null) {
            val sender = if (tapped.isOutgoing) "You" else tapped.senderName ?: ui.chat?.title
            val time = formatChatTime(tapped.date)
            viewerMedia = listOf(
                MediaViewerItem.Video(
                    fileId = content.fileId,
                    fileName = content.fileName,
                    thumbnailFileId = content.thumbnailFileId,
                    miniThumbnail = content.miniThumbnail,
                    durationSeconds = content.durationSeconds,
                    title = sender,
                    subtitle = time,
                    caption = content.caption.takeIf { it.isNotBlank() },
                ),
            ) to 0
        }
    }
    val showJump by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
    val selectionSummary = remember(ui.messages, ui.selectedIds, ui.selectionActions) {
        summarizeMessageSelection(ui.selectedMessages, ui.selectionActions)
    }

    BackHandler(enabled = ui.selecting) { actions.onClearSelection() }
    BackHandler(enabled = ui.searching && !ui.selecting) { actions.onCloseSearch() }

    val secret = ui.chat?.secretChat
    val activeMatch = ui.activeSearchMessage
    val peer = ui.peer?.takeIf { !it.isSelf }
    val shareText = peer?.takeIf { it.phone != null || it.username != null }?.let { p ->
        listOfNotNull(p.fullName, p.phone, p.username?.let { "@$it" }).joinToString("\n")
    }
    val profileUserId = when (ui.chat?.kind) {
        ChatKind.Private -> ui.chat.id
        ChatKind.Secret -> secret?.peerUserId
        else -> null
    }

    LaunchedEffect(activeMatch?.id, items.size) {
        val targetId = activeMatch?.id ?: return@LaunchedEffect
        val index = items.indexOfFirst { it is ChatItem.Msg && it.message.id == targetId }
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }

    LaunchedEffect(ui.chat?.id, newestMessage?.id) {
        val prev = previousTopMessageId
        previousTopMessageId = newestMessage?.id
        if (shouldAutoScrollToLatest(prev, newestMessage, listState.firstVisibleItemIndex, listState.isScrollInProgress)) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(ui.copiedText) {
        ui.copiedText?.let { value ->
            clipboard.setText(AnnotatedString(value))
            actions.onConsumedCopiedText()
        }
    }

    LaunchedEffect(ui.notice) {
        ui.notice?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            actions.onDismissNotice()
        }
    }

    LaunchedEffect(listState, items.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (last >= items.size - 5) actions.onLoadOlder() }
    }

    ChatBackground(modifier) {
        Scaffold(
            modifier = Modifier.imePadding(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                if (ui.selecting) {
                    ChatSelectionTopBar(
                        summary = selectionSummary,
                        onClearSelection = actions.onClearSelection,
                        onReply = { selectionSummary.single?.let(actions.onReply) },
                        onForward = { actions.onOpenForward(selectionSummary.forwardableIds, selectionSummary.canHideSenderOnForward) },
                        onEdit = { selectionSummary.single?.let(actions.onEdit) },
                        onPin = { selectionSummary.single?.let(actions.onTogglePin) },
                        onCopyLink = { selectionSummary.single?.let(actions.onCopyLink) },
                        onCopy = {
                            selectionSummary.copyText?.let { text ->
                                clipboard.setText(AnnotatedString(text))
                                val toastText = if (selectionSummary.count == 1) "Message copied" else "${selectionSummary.count} messages copied"
                                Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                            }
                            actions.onClearSelection()
                        },
                        onDelete = { confirmDelete = true },
                    )
                } else if (ui.searching) {
                    ChatSearchTopBar(
                        query = ui.searchQuery,
                        searching = ui.searchingInProgress,
                        activeIndex = ui.activeSearchIndex,
                        totalResults = ui.searchResults.size,
                        onQueryChange = actions.onSearchQueryChange,
                        onNextResult = actions.onNextSearchResult,
                        onPreviousResult = actions.onPreviousSearchResult,
                        onClose = actions.onCloseSearch,
                    )
                } else {
                    ChatTopBar(
                        chat = ui.chat,
                        showBack = showBack,
                        onBack = actions.onBack,
                        isSecretKeyVerified = ui.isSecretKeyVerified,
                        isSecretKeyChanged = ui.isSecretKeyChanged,
                        onOpenProfile = profileUserId?.let { id -> { actions.onOpenProfile(id) } },
                        onOpenSearch = actions.onOpenSearch.takeIf { ui.chat != null },
                        onToggleMute = actions.onToggleMute.takeIf { ui.chat != null },
                        onShowEncryptionKey = actions.onShowEncryptionKey.takeIf { secret?.stage == SecretChatStage.Ready },
                        onOpenAutoDelete = actions.onOpenAutoDelete.takeIf {
                            val c = ui.chat ?: return@takeIf false
                            if (secret != null) secret.stage == SecretChatStage.Ready
                            else c.id != 777000L
                        },
                        onCloseSecretChat = actions.onAskCloseSecret.takeIf { secret != null && secret.stage != SecretChatStage.Closed },
                        onAskClearHistory = actions.onAskClearHistory.takeIf { ui.chat != null },
                        onAskDeleteChat = actions.onAskDeleteChat.takeIf { ui.chat != null },
                        onShareContact = shareText?.let { text ->
                            {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(send, "Share contact"))
                            }
                        },
                        blocked = ui.peerBlocked,
                        onToggleBlock = {
                            actions.onAskPeerConfirm(if (ui.peerBlocked) ProfileConfirm.Unblock else ProfileConfirm.Block)
                        }.takeIf { peer != null },
                        onReport = actions.onStartReport.takeIf { peer != null },
                    )
                }
            },
            bottomBar = {
                if (secret != null && secret.stage != SecretChatStage.Ready) {
                    SecretChatStatusBar(ui.chat.title, secret.stage)
                } else {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        MessageComposer(
                            contentMaxWidth = ContentMaxWidth,
                            replyingTo = ui.replyingTo,
                            editing = ui.editing,
                            onCancel = actions.onCancelCompose,
                            onTyping = actions.onTyping,
                            onSend = actions.onSend,
                            onPhoto = actions.onPhoto,
                            onPhotoFailed = actions.onPhotoFailed,
                            onAttach = actions.onAttach,
                            onAttachFailed = actions.onAttachFailed,
                        )
                    }
                }
            },
        ) { padding ->
            val pinnedMessage = remember(ui.messages) { ui.messages.firstOrNull { it.isPinned } }
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (secret != null && secret.stage == SecretChatStage.Ready && (!ui.isSecretKeyVerified || ui.isSecretKeyChanged)) {
                    EncryptionVerificationBanner(
                        isKeyChanged = ui.isSecretKeyChanged,
                        onClick = actions.onShowEncryptionKey,
                    )
                }
                if (pinnedMessage != null) {
                    PinnedMessageBar(
                        message = pinnedMessage,
                        onClick = {
                            scope.launch {
                                val index = items.indexOfFirst { it is ChatItem.Msg && it.message.id == pinnedMessage.id }
                                if (index >= 0) listState.animateScrollToItem(index)
                            }
                        },
                        onUnpin = { actions.onTogglePin(pinnedMessage) },
                    )
                }
                if (activeMatch != null && items.none { it is ChatItem.Msg && it.message.id == activeMatch.id }) {
                    SearchMatchBanner(
                        match = activeMatch,
                        index = ui.activeSearchIndex,
                        total = ui.searchResults.size,
                        canLoadOlder = !ui.reachedStart,
                        onLoadOlder = actions.onLoadOlder,
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    when {
                        ui.loading -> Box(Modifier.widthIn(max = ContentMaxWidth).fillMaxSize()) { ChatSkeleton() }
                        ui.messages.isEmpty() -> Box(Modifier.widthIn(max = ContentMaxWidth).fillMaxSize()) {
                            EmptyState(
                                Illustration.NoMessages, "No messages yet", subtitle = "Say hello to start the conversation.",
                                suggestions = listOf("Hi 👋", "Hello!", "How are you?", "😊"), onSuggestion = actions.onSend,
                            )
                        }
                        else -> LazyColumn(
                            state = listState,
                            reverseLayout = true,
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                                items(items, key = { it.key }) { item ->
                                    when (item) {
                                        is ChatItem.DayHeader -> DayHeader(item.label)
                                        is ChatItem.Msg -> {
                                            val canQuickReply = !ui.selecting &&
                                                (secret == null || secret.stage == SecretChatStage.Ready) &&
                                                item.message.status != DeliveryStatus.Sending &&
                                                item.message.status != DeliveryStatus.Failed
                                            MessageBubble(
                                                item = item,
                                                selecting = ui.selecting,
                                                selected = item.message.id in ui.selectedIds,
                                                highlighted = activeMatch?.id == item.message.id,
                                                onClick = { if (ui.selecting) actions.onToggleSelect(item.message) },
                                                onLongPress = { actions.onToggleSelect(item.message) },
                                                onDoubleClick = if (canQuickReply) {
                                                    { actions.onQuickReply(item.message) }
                                                } else null,
                                                onOpenPhoto = openPhotoGallery,
                                                onOpenVideo = openSingleVideo,
                                                onOpenDocument = { tapped, localPath ->
                                                    val doc = tapped.content as? MessageContent.Document ?: return@MessageBubble
                                                    if (doc.isPdf) {
                                                        viewerPdf = tapped
                                                    } else if (localPath != null) {
                                                        openLocalFileExternally(context, localPath, doc.mimeType, doc.fileName)
                                                    } else if (fileAccess != null) {
                                                        scope.launch {
                                                            try {
                                                                fileAccess.download(doc.fileId)
                                                            } catch (_: Exception) {
                                                                Toast.makeText(context, "Couldn't download ${doc.fileName}", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    androidx.compose.animation.AnimatedVisibility(
                            visible = showJump,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut(),
                        ) {
                            SmallFloatingActionButton(
                                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ) { Icon(AppIcons.ArrowDown, "Jump to latest") }
                        }
                        ui.error?.let { err ->
                            Surface(
                                Modifier.align(Alignment.TopCenter).padding(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = RoundedCornerShape(16.dp),
                                shadowElevation = 3.dp,
                            ) {
                                Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(err, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium)
                                    TextButton(onClick = actions.onDismissError) { Text("OK") }
                                }
                            }
                        }
                    }
                }
            }
        }

    if (confirmDelete && selectionSummary.canDelete) {
        DeleteMessageDialog(
            count = selectionSummary.deletableIds.size,
            canDeleteForEveryone = selectionSummary.canDeleteForEveryone,
            canDeleteForMe = selectionSummary.canDeleteForMe,
            onDismiss = { confirmDelete = false },
            onDelete = { forEveryone ->
                actions.onDeleteSelected(selectionSummary.deletableIds, forEveryone)
                confirmDelete = false
            },
        )
    }

    if (ui.showEncryptionKey && secret != null) {
        SecretChatKeyDialog(
            chatTitle = ui.chat.title,
            details = secret,
            isVerified = ui.isSecretKeyVerified,
            isKeyChanged = ui.isSecretKeyChanged,
            onCopyFingerprint = { fp ->
                clipboard.setText(AnnotatedString(fp))
                Toast.makeText(context, "Fingerprint copied", Toast.LENGTH_SHORT).show()
            },
            onVerify = actions.onVerifyEncryptionKey,
            onRevokeVerification = actions.onRevokeEncryptionKey,
            onDismiss = actions.onDismissEncryptionKey,
        )
    }

    val chat = ui.chat
    if (ui.showAutoDeletePicker && chat != null) {
        AutoDeleteTimerDialog(
            selectedSeconds = secret?.autoDeleteSeconds ?: chat.autoDeleteSeconds,
            isSecretChat = secret != null,
            onSelect = actions.onSelectAutoDelete,
            onDismiss = actions.onDismissAutoDelete,
        )
    }

    if (ui.confirmCloseSecret && secret != null) {
        CloseSecretChatDialog(
            onConfirm = actions.onConfirmCloseSecret,
            onDismiss = actions.onDismissCloseSecret,
        )
    }

    if (ui.confirmClearHistory && chat != null) {
        ChatHistoryConfirmDialog(
            title = "Clear chat history?",
            message = "All messages in ${chat.title} will be removed from this chat.",
            confirmLabel = "Clear chat",
            canDeleteForEveryone = chat.canDeleteForEveryone,
            revokeLabel = "Also clear for ${chat.title}",
            onConfirm = actions.onConfirmClearHistory,
            onDismiss = actions.onDismissClearHistory,
        )
    }

    ProfileConfirmDialog(
        confirm = ui.confirmPeer,
        name = ui.peer?.fullName ?: chat?.title ?: "this user",
        onConfirmBlock = actions.onConfirmBlock,
        onConfirmDeleteContact = actions.onConfirmDeleteContact,
        onConfirmDeleteChat = { _ -> },
        onDismiss = actions.onDismissPeerConfirm,
    )
    ui.report?.let {
        ReportDialog(it, actions.onChooseReportOption, actions.onSubmitReportText, actions.onDismissReport)
    }

    if (ui.confirmDeleteChat && chat != null) {
        val isLeave = chat.kind == ChatKind.Group || chat.kind == ChatKind.Channel
        ChatHistoryConfirmDialog(
            title = when (chat.kind) {
                ChatKind.Group -> "Leave ${chat.title}?"
                ChatKind.Channel -> "Leave channel?"
                else -> "Delete chat with ${chat.title}?"
            },
            message = if (isLeave) {
                "You will leave ${chat.title} and remove it from your chat list."
            } else {
                "This chat and its history will be removed from your chat list."
            },
            confirmLabel = when (chat.kind) {
                ChatKind.Group -> "Leave group"
                ChatKind.Channel -> "Leave channel"
                else -> "Delete chat"
            },
            canDeleteForEveryone = !isLeave && chat.canDeleteForEveryone,
            revokeLabel = "Also delete for ${chat.title}",
            onConfirm = actions.onConfirmDeleteChat,
            onDismiss = actions.onDismissDeleteChat,
        )
    }

    viewerMedia?.let { (gallery, startIdx) ->
        FullScreenMediaViewer(
            items = gallery,
            initialIndex = startIdx,
            onDismiss = { viewerMedia = null },
        )
    }

    viewerPdf?.let { msg ->
        val d = msg.content as? MessageContent.Document
        if (d != null) {
            FullScreenPdfViewer(
                fileId = d.fileId,
                fileName = d.fileName,
                title = if (msg.isOutgoing) "You" else msg.senderName ?: ui.chat?.title,
                onDismiss = { viewerPdf = null },
            )
        }
    }

    if (ui.forwardingIds.isNotEmpty()) {
        ForwardMessageSheet(
            count = ui.forwardingIds.size,
            chats = ui.forwardTargets,
            canHideSender = ui.canHideSenderOnForward,
            forwarding = ui.forwarding,
            onSelectChat = actions.onForwardTo,
            onDismiss = actions.onDismissForward,
        )
    }
}

@Composable
private fun SearchMatchBanner(
    match: Message,
    index: Int,
    total: Int,
    canLoadOlder: Boolean,
    onLoadOlder: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxWidth(), color = greyPageCardColor()) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(AppIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text(
                        "Match ${index + 1} of $total (older message)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        previewOf(match),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (canLoadOlder) {
                    TextButton(onClick = onLoadOlder) { Text("Load older") }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun PinnedMessageBar(
    message: Message,
    onClick: () -> Unit,
    onUnpin: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = greyPageCardColor(),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 6.dp, end = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(AppIcons.Pin, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text("Pinned message", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Text(
                        previewOf(message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onUnpin) {
                    Icon(AppIcons.Close, contentDescription = "Unpin message", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun EncryptionVerificationBanner(
    isKeyChanged: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = if (isKeyChanged) MaterialTheme.colorScheme.errorContainer else greyPageCardColor(),
        contentColor = if (isKeyChanged) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    if (isKeyChanged) AppIcons.Info else AppIcons.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (isKeyChanged) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (isKeyChanged) {
                        "Encryption key changed · Tap to re-verify"
                    } else {
                        "End-to-end encrypted · Verify key"
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SettingsChevron()
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
