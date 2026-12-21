package io.github.prateekthakur272.xenora.presentation.features.profile.composable

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.SharedMediaFilter
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import io.github.prateekthakur272.xenora.presentation.common.formatChatTime
import io.github.prateekthakur272.xenora.presentation.common.rememberCustomTabUriHandler
import io.github.prateekthakur272.xenora.presentation.features.settings.composable.SettingsSectionLabel
import io.github.prateekthakur272.xenora.presentation.media.LocalFileAccess
import io.github.prateekthakur272.xenora.presentation.media.MediaViewerItem
import io.github.prateekthakur272.xenora.presentation.media.PlayGlyph
import io.github.prateekthakur272.xenora.presentation.media.formatFileSize
import io.github.prateekthakur272.xenora.presentation.media.formatMediaDuration
import io.github.prateekthakur272.xenora.presentation.media.openLocalFileExternally
import io.github.prateekthakur272.xenora.presentation.media.rememberFileState
import kotlinx.coroutines.launch

private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)

internal fun extractFirstUrl(message: Message): String? {
    val text = message.content as? MessageContent.Text ?: return null
    return text.urlPreview?.url?.takeIf { it.isNotBlank() }
        ?: URL_REGEX.find(text.text)?.value?.trimEnd('.', ',', ')', ']', ';')
}

/** Tabbed shared media section (Media grid, Files list, Links list) rendered inside a profile screen. */
@Composable
internal fun SharedMediaSection(
    selectedTab: SharedMediaFilter,
    items: List<Message>,
    loading: Boolean,
    hasMore: Boolean,
    onSelectTab: (SharedMediaFilter) -> Unit,
    onLoadMore: () -> Unit,
    onOpenMediaGallery: (List<MediaViewerItem>, Int) -> Unit,
    onOpenPdf: (Message) -> Unit,
    chatTitle: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        SettingsSectionLabel("Shared media")
        SharedMediaTabRow(selectedTab, onSelectTab)
        when {
            loading && items.isEmpty() -> {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppLoader(size = 24.dp, strokeWidth = 2.4.dp)
                }
            }
            items.isEmpty() -> {
                val emptyText = when (selectedTab) {
                    SharedMediaFilter.Media -> "No photos or videos shared yet"
                    SharedMediaFilter.Files -> "No files shared yet"
                    SharedMediaFilter.Links -> "No links shared yet"
                }
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        emptyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> {
                when (selectedTab) {
                    SharedMediaFilter.Media -> SharedMediaGrid(items, chatTitle, onOpenMediaGallery)
                    SharedMediaFilter.Files -> SharedFilesList(items, onOpenPdf)
                    SharedMediaFilter.Links -> SharedLinksList(items)
                }
                if (loading) {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppLoader(size = 20.dp, strokeWidth = 2.dp)
                    }
                } else if (hasMore) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextButton(onClick = onLoadMore) {
                            Text("Load more")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedMediaTabRow(
    selected: SharedMediaFilter,
    onSelect: (SharedMediaFilter) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            SharedMediaFilter.entries.forEach { tab ->
                val isSelected = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(tab) }
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) primary else muted,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(0.6f)
                            .height(2.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(if (isSelected) primary else Color.Transparent),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SharedMediaGrid(
    messages: List<Message>,
    chatTitle: String?,
    onOpenGallery: (List<MediaViewerItem>, Int) -> Unit,
) {
    val mediaMessages = remember(messages) {
        messages.filter { it.content is MessageContent.Photo || it.content is MessageContent.Video }
    }
    val gallery = remember(mediaMessages, chatTitle) {
        mediaMessages.mapNotNull { msg ->
            val sender = if (msg.isOutgoing) "You" else msg.senderName ?: chatTitle
            val time = formatChatTime(msg.date)
            when (val c = msg.content) {
                is MessageContent.Photo -> MediaViewerItem.Photo(
                    fileId = c.fileId,
                    thumbnailFileId = c.thumbnailFileId,
                    miniThumbnail = c.miniThumbnail,
                    title = sender,
                    subtitle = time,
                    caption = c.caption.takeIf { it.isNotBlank() },
                )
                is MessageContent.Video -> MediaViewerItem.Video(
                    fileId = c.fileId,
                    fileName = c.fileName,
                    thumbnailFileId = c.thumbnailFileId,
                    miniThumbnail = c.miniThumbnail,
                    durationSeconds = c.durationSeconds,
                    title = sender,
                    subtitle = time,
                    caption = c.caption.takeIf { it.isNotBlank() },
                )
                else -> null
            }
        }
    }
    val rows = remember(mediaMessages) { mediaMessages.chunked(3) }
    Column(Modifier.fillMaxWidth().padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEachIndexed { rowIdx, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEachIndexed { colIdx, msg ->
                    val index = rowIdx * 3 + colIdx
                    SharedMediaTile(
                        message = msg,
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        onClick = { onOpenGallery(gallery, index) },
                    )
                }
                repeat(3 - row.size) {
                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                }
            }
        }
    }
}

@Composable
private fun SharedMediaTile(
    message: Message,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val photo = message.content as? MessageContent.Photo
    val video = message.content as? MessageContent.Video
    val thumbId = photo?.thumbnailFileId ?: photo?.fileId ?: video?.thumbnailFileId
    val mini = photo?.miniThumbnail ?: video?.miniThumbnail
    val thumb = rememberFileState(thumbId)

    Box(
        modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            thumb?.path != null -> AsyncImage(
                model = thumb.path,
                contentDescription = if (video != null) "Video" else "Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            mini != null -> AsyncImage(
                model = mini,
                contentDescription = if (video != null) "Video" else "Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(4.dp),
            )
            video != null -> Icon(
                AppIcons.Video,
                contentDescription = "Video",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
            else -> Icon(
                AppIcons.Image,
                contentDescription = "Photo",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
        }
        if (video != null) {
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp),
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.6f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    PlayGlyph(sizeDp = 9, tint = Color.White)
                    Text(
                        text = formatMediaDuration(video.durationSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedFilesList(
    messages: List<Message>,
    onOpenPdf: (Message) -> Unit,
) {
    val context = LocalContext.current
    val fileAccess = LocalFileAccess.current
    val scope = rememberCoroutineScope()
    val docs = remember(messages) {
        messages.filter { it.content is MessageContent.Document }
    }
    Column(Modifier.fillMaxWidth()) {
        docs.forEach { msg ->
            val doc = msg.content as MessageContent.Document
            val fileState = rememberFileState(doc.fileId, autoDownload = false)
            val meta = remember(doc.fileSizeBytes, msg.date) {
                listOf(formatFileSize(doc.fileSizeBytes), formatChatTime(msg.date))
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        when {
                            doc.isPdf -> onOpenPdf(msg)
                            fileState?.path != null -> openLocalFileExternally(context, fileState.path, doc.mimeType, doc.fileName)
                            fileAccess != null -> scope.launch {
                                try {
                                    fileAccess.download(doc.fileId)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Couldn't download ${doc.fileName}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (doc.isPdf) {
                            Text("PDF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(AppIcons.File, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        doc.fileName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (meta.isNotEmpty()) {
                        Text(
                            meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                if (fileState?.downloading == true) {
                    AppLoader(size = 18.dp, strokeWidth = 2.dp, progress = fileState.progress.takeIf { it > 0f }?.let { p -> { p } })
                } else if (fileState?.path == null && !doc.isPdf) {
                    Icon(
                        AppIcons.Download,
                        contentDescription = "Download",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedLinksList(messages: List<Message>) {
    val uriHandler = rememberCustomTabUriHandler()
    Column(Modifier.fillMaxWidth()) {
        messages.forEach { msg ->
            val content = msg.content as? MessageContent.Text ?: return@forEach
            val url = remember(msg) { extractFirstUrl(msg) } ?: return@forEach
            val preview = content.urlPreview
            val title = preview?.title ?: preview?.siteName ?: preview?.displayUrl ?: url
            val subtitle = listOfNotNull(
                (preview?.displayUrl ?: url).takeIf { it != title },
                formatChatTime(msg.date).takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { uriHandler.openUri(url) }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Link, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotEmpty()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
