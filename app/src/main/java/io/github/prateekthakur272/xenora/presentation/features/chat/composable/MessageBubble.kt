package io.github.prateekthakur272.xenora.presentation.features.chat.composable

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.prateekthakur272.xenora.domain.model.CallEndReason
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.UrlPreview
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import io.github.prateekthakur272.xenora.presentation.common.MessageStatusMark
import io.github.prateekthakur272.xenora.presentation.common.formatMessageTime
import io.github.prateekthakur272.xenora.presentation.common.greyPageCardColor
import io.github.prateekthakur272.xenora.presentation.features.chat.model.ChatItem
import io.github.prateekthakur272.xenora.presentation.features.chat.screen.ContentMaxWidth
import io.github.prateekthakur272.xenora.presentation.features.chat.util.isEmojiOnly
import io.github.prateekthakur272.xenora.presentation.media.LocalFileAccess
import io.github.prateekthakur272.xenora.presentation.media.PauseGlyph
import io.github.prateekthakur272.xenora.presentation.media.PhotoContent
import io.github.prateekthakur272.xenora.presentation.media.PlayGlyph
import io.github.prateekthakur272.xenora.presentation.media.formatFileSize
import io.github.prateekthakur272.xenora.presentation.media.formatMediaDuration
import io.github.prateekthakur272.xenora.presentation.media.rememberFileState
import io.github.prateekthakur272.xenora.presentation.media.rememberPdfFirstPagePreview
import java.net.URI
import kotlinx.coroutines.launch

/** Colours of one bubble. Outgoing bubbles are solid brand colour; incoming ones are a neutral surface. */
private class BubbleStyle(val container: Color, val content: Color, val meta: Color, val accent: Color, val quoteBackground: Color)

@Composable
private fun bubbleStyle(outgoing: Boolean): BubbleStyle {
    val c = MaterialTheme.colorScheme
    return if (outgoing) BubbleStyle(c.primary, c.onPrimary, c.onPrimary.copy(alpha = 0.74f), c.onPrimary, c.onPrimary.copy(alpha = 0.16f))
    // Incoming bubbles are solid cards that stand off the wallpaper: near-white in light theme, the lightest surface in dark.
    else BubbleStyle(if (c.background.luminance() > 0.5f) c.surface else c.surfaceContainerHighest, c.onSurface, c.onSurfaceVariant, c.primary, c.primary.copy(alpha = 0.08f))
}

private val BigCorner = 18.dp
private val SmallCorner = 5.dp

/**
 * Corners: all round, except the side the sender is on, whose bottom corner is small (the "tail") and whose
 * top corner is small too when this bubble continues a group from above.
 */
private fun bubbleShape(outgoing: Boolean, joinedAbove: Boolean): RoundedCornerShape {
    val top = if (joinedAbove) SmallCorner else BigCorner
    return if (outgoing) RoundedCornerShape(BigCorner, top, SmallCorner, BigCorner) // TL, TR, BR, BL
    else RoundedCornerShape(top, BigCorner, BigCorner, SmallCorner)
}

/** Limits a bubble to [fraction] of the available width, and to [max]. */
private fun Modifier.bubbleWidth(fraction: Float = 0.84f, max: Dp = 520.dp) = layout { measurable, constraints ->
    val limit = minOf((constraints.maxWidth * fraction).toInt(), max.roundToPx())
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = limit))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MessageBubble(
    item: ChatItem.Msg,
    selecting: Boolean,
    selected: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleClick: (() -> Unit)? = null,
    onOpenPhoto: ((Message) -> Unit)? = null,
    onOpenVideo: ((Message) -> Unit)? = null,
    onOpenDocument: ((Message, localPath: String?) -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val handleDoubleClick: (() -> Unit)? = onDoubleClick?.let { reply ->
        {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            reply()
        }
    }
    val message = item.message
    val outgoing = message.isOutgoing
    val style = bubbleStyle(outgoing)
    val text = (message.content as? MessageContent.Text)?.text
    val emojiOnly = text != null && message.replyTo == null && isEmojiOnly(text) &&
        (message.content as? MessageContent.Text)?.urlPreview == null
    val photo = message.content as? MessageContent.Photo
    val video = message.content as? MessageContent.Video
    val document = message.content as? MessageContent.Document
    val call = message.content as? MessageContent.Call
    val location = message.content as? MessageContent.Location
    val isVisualMedia = photo != null || video != null
    val rowBg by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
            highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 150),
        label = "message-selection-bg",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress,
                onDoubleClick = handleDoubleClick,
            )
            .padding(horizontal = 12.dp, vertical = if (item.groupedWithOlder) 4.dp else 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, if (outgoing) Alignment.End else Alignment.Start),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        if (!outgoing) {
            SelectionCheckBadge(visible = selecting, selected = selected)
        }
        Box {
            if (emojiOnly) {
                Column(horizontalAlignment = if (outgoing) Alignment.End else Alignment.Start) {
                    Text(text!!.trim(), fontSize = 52.sp, lineHeight = 60.sp)
                    MetaPill(message)
                }
            } else {
                Surface(
                    modifier = Modifier.bubbleWidth(
                        fraction = if (isVisualMedia) 0.72f else if (document?.isPdf == true) 0.78f else 0.80f,
                        max = if (isVisualMedia) 340.dp else 520.dp,
                    ),
                    shape = bubbleShape(outgoing, item.groupedWithOlder),
                    color = style.container,
                    contentColor = style.content,
                    // Flat, no shadow. A hairline edge on incoming bubbles keeps their outline on any wallpaper colour.
                    border = if (outgoing) null else BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                ) {
                    when {
                        photo != null -> PhotoBody(
                            message = message,
                            photo = photo,
                            style = style,
                            showSender = !outgoing && !item.groupedWithOlder,
                            selecting = selecting,
                            onSelectClick = onClick,
                            onLongPress = onLongPress,
                            onDoubleClick = handleDoubleClick,
                            onOpenPhoto = onOpenPhoto,
                        )
                        video != null -> VideoBody(
                            message = message,
                            video = video,
                            style = style,
                            showSender = !outgoing && !item.groupedWithOlder,
                            selecting = selecting,
                            onSelectClick = onClick,
                            onLongPress = onLongPress,
                            onDoubleClick = handleDoubleClick,
                            onOpenVideo = onOpenVideo,
                        )
                        document != null -> DocumentBody(
                            message = message,
                            doc = document,
                            style = style,
                            showSender = !outgoing && !item.groupedWithOlder,
                            selecting = selecting,
                            onSelectClick = onClick,
                            onLongPress = onLongPress,
                            onDoubleClick = handleDoubleClick,
                            onOpenDocument = onOpenDocument,
                        )
                        call != null -> CallBody(
                            message = message,
                            call = call,
                            style = style,
                            showSender = !outgoing && !item.groupedWithOlder,
                        )
                        location != null -> LocationBody(
                            message = message,
                            location = location,
                            style = style,
                            showSender = !outgoing && !item.groupedWithOlder,
                            selecting = selecting,
                            onSelectClick = onClick,
                            onLongPress = onLongPress,
                            onDoubleClick = handleDoubleClick,
                        )
                        else -> TextBody(
                            message = message,
                            style = style,
                            showSender = !outgoing && !item.groupedWithOlder,
                            selecting = selecting,
                            onSelectClick = onClick,
                            onLongPress = onLongPress,
                            onDoubleClick = handleDoubleClick,
                        )
                    }
                }
            }
        }
        if (outgoing) {
            SelectionCheckBadge(visible = selecting, selected = selected)
        }
        }
    }
}

@Composable
private fun SelectionCheckBadge(visible: Boolean, selected: Boolean, modifier: Modifier = Modifier) {
    val fill by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        animationSpec = tween(150),
        label = "check-fill",
    )
    val border by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        animationSpec = tween(150),
        label = "check-border",
    )
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = scaleIn(tween(150)) + fadeIn(tween(150)),
        exit = scaleOut(tween(120)) + fadeOut(tween(120)),
    ) {
        Surface(
            modifier = Modifier.size(22.dp),
            shape = CircleShape,
            color = fill,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            border = BorderStroke(1.5.dp, border),
        ) {
            AnimatedVisibility(
                visible = selected,
                enter = scaleIn(tween(120)) + fadeIn(tween(120)),
                exit = scaleOut(tween(90)) + fadeOut(tween(90)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun TextBody(
    message: Message,
    style: BubbleStyle,
    showSender: Boolean,
    selecting: Boolean,
    onSelectClick: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleClick: (() -> Unit)?,
) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
        SenderName(message, showSender, style)
        ForwardedHeader(message.forwardedFrom, style.meta)
        message.replyTo?.let { ReplyQuote(it.author, it.preview, style.accent, style.quoteBackground, style.content) }
        when (val c = message.content) {
            is MessageContent.Text -> {
                val preview = c.urlPreview ?: extractFirstUrl(c.text)?.let(::fallbackUrlPreview)
                if (preview != null) {
                    Text(
                        text = linkifiedText(c.text, style.accent),
                        style = MaterialTheme.typography.bodyLarge.copy(color = style.content),
                    )
                    UrlPreviewCard(
                        preview = preview,
                        style = style,
                        selecting = selecting,
                        onSelectClick = onSelectClick,
                        onLongPress = onLongPress,
                        onDoubleClick = onDoubleClick,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.CenterEnd) {
                        MessageMeta(message, style.meta)
                    }
                } else {
                    TextWithMeta(c.text, message, style)
                }
            }
            is MessageContent.Unsupported -> TextWithMeta("[${c.label}]", message, style, italic = true)
            is MessageContent.Photo, is MessageContent.Video, is MessageContent.Document, is MessageContent.Call, is MessageContent.Location -> Unit
        }
    }
}

internal fun buildGeoUri(latitude: Double, longitude: Double, label: String? = null): String {
    val cleanLabel = label?.takeIf { it.isNotBlank() } ?: "Location"
    return "geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(cleanLabel)})"
}

private fun openLocationInMaps(context: Context, location: MessageContent.Location) {
    val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGeoUri(location.latitude, location.longitude, location.title)))
    val openedGeo = runCatching {
        context.startActivity(geoIntent)
        true
    }.getOrDefault(false)
    if (openedGeo) return

    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=${location.latitude},${location.longitude}"))
    runCatching {
        context.startActivity(webIntent)
    }.onFailure {
        Toast.makeText(context, "Couldn't open maps app", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LocationBody(
    message: Message,
    location: MessageContent.Location,
    style: BubbleStyle,
    showSender: Boolean,
    selecting: Boolean,
    onSelectClick: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleClick: (() -> Unit)?,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .combinedClickable(
                onClick = { if (selecting) onSelectClick() else openLocationInMaps(context, location) },
                onLongClick = onLongPress,
                onDoubleClick = onDoubleClick,
            )
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
    ) {
        if (showSender) message.senderName?.let {
            Text(it, color = style.accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(vertical = 2.dp),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = style.quoteBackground,
                contentColor = style.accent,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(AppIcons.Location, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = location.displayTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = location.displaySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.meta,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Text(
                        text = "Open in Maps",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = style.accent,
                    )
                    MessageMeta(message, style.meta)
                }
            }
        }
    }
}

@Composable
private fun CallBody(
    message: Message,
    call: MessageContent.Call,
    style: BubbleStyle,
    showSender: Boolean,
) {
    val outgoing = message.isOutgoing
    val isMissedOrDeclined = !outgoing && (call.reason == CallEndReason.Missed || call.reason == CallEndReason.Declined)
    val badgeBg = if (isMissedOrDeclined) MaterialTheme.colorScheme.error.copy(alpha = 0.14f) else style.quoteBackground
    val badgeTint = if (isMissedOrDeclined) MaterialTheme.colorScheme.error else style.accent
    val subtitleColor = if (isMissedOrDeclined) MaterialTheme.colorScheme.error else style.meta
    val icon = if (call.isVideo) AppIcons.Video else AppIcons.Phone

    Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp)) {
        if (showSender) message.senderName?.let {
            Text(it, color = style.accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(vertical = 2.dp),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = badgeBg,
                contentColor = badgeTint,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = call.title(outgoing),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = call.subtitle(outgoing),
                        style = MaterialTheme.typography.labelMedium,
                        color = subtitleColor,
                        maxLines = 1,
                    )
                    MessageMeta(message, style.meta)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UrlPreviewCard(
    preview: UrlPreview,
    style: BubbleStyle,
    selecting: Boolean,
    onSelectClick: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val thumb = rememberFileState(preview.thumbnailFileId)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(style.quoteBackground)
            .combinedClickable(
                onClick = {
                    if (selecting) {
                        onSelectClick()
                    } else {
                        runCatching {
                            val target = if (preview.url.startsWith("http://") || preview.url.startsWith("https://")) preview.url
                            else "https://${preview.url}"
                            uriHandler.openUri(target)
                        }
                    }
                },
                onLongClick = onLongPress,
                onDoubleClick = onDoubleClick,
            )
            .height(IntrinsicSize.Min),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(style.accent))
        Row(
            modifier = Modifier.weight(1f).padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val header = preview.siteName ?: hostOfUrl(preview.displayUrl)
                if (!header.isNullOrBlank()) {
                    Text(
                        header,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!preview.title.isNullOrBlank()) {
                    Text(
                        preview.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!preview.description.isNullOrBlank()) {
                    Text(
                        preview.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.content.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (preview.title.isNullOrBlank()) {
                    Text(
                        preview.displayUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.content.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val thumbPath = thumb?.path
            if (thumbPath != null) {
                AsyncImage(
                    model = thumbPath,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(62.dp).clip(RoundedCornerShape(8.dp)),
                )
            } else if (preview.thumbnailFileId == null && preview.title == null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(style.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Link, contentDescription = null, modifier = Modifier.size(18.dp), tint = style.accent)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoBody(
    message: Message,
    video: MessageContent.Video,
    style: BubbleStyle,
    showSender: Boolean,
    selecting: Boolean,
    onSelectClick: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    onOpenVideo: ((Message) -> Unit)?,
) {
    val thumb = rememberFileState(video.thumbnailFileId)
    val videoFile = rememberFileState(video.fileId, autoDownload = false)
    val fileAccess = LocalFileAccess.current
    val scope = rememberCoroutineScope()
    val isDownloaded = videoFile?.path != null
    val isDownloading = videoFile?.downloading == true && !isDownloaded
    val ratio = if (video.width > 0 && video.height > 0) (video.width.toFloat() / video.height).coerceIn(0.6f, 1.8f) else 1.33f

    val handleVideoTap: () -> Unit = {
        if (selecting) onSelectClick()
        else onOpenVideo?.invoke(message)
    }

    Column(Modifier.padding(3.dp)) {
        if (showSender) Box(Modifier.padding(horizontal = 9.dp, vertical = 4.dp)) { SenderName(message, true, style) }
        message.forwardedFrom?.let {
            Box(Modifier.padding(horizontal = 9.dp, vertical = 2.dp)) { ForwardedHeader(it, style.meta) }
        }
        message.replyTo?.let {
            Box(Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) { ReplyQuote(it.author, it.preview, style.accent, style.quoteBackground, style.content) }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A1D22))
                .combinedClickable(onClick = handleVideoTap, onLongClick = onLongPress, onDoubleClick = onDoubleClick),
            contentAlignment = Alignment.Center,
        ) {
            val thumbPath = thumb?.path
            if (thumbPath != null) {
                AsyncImage(
                    model = thumbPath,
                    contentDescription = "Video thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (video.miniThumbnail != null) {
                AsyncImage(
                    model = video.miniThumbnail,
                    contentDescription = "Video preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(8.dp),
                )
            }
            // Telegram-style center Play button: always plays (streaming if not fully downloaded)
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PlayGlyph(sizeDp = 24, tint = Color.White)
                }
            }
            // Bottom-start corner Download / Pause button: only triggers background download without playing
            if (!isDownloaded) {
                Surface(
                    onClick = {
                        if (selecting) {
                            onSelectClick()
                        } else {
                            scope.launch {
                                try {
                                    if (isDownloading) fileAccess?.pause?.invoke(video.fileId)
                                    else fileAccess?.download?.invoke(video.fileId)
                                } catch (_: Exception) {}
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp)
                        .size(38.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.60f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val prog = videoFile?.progress ?: 0f
                        if (isDownloading) {
                            AppLoader(
                                size = 32.dp,
                                color = Color.White,
                                strokeWidth = 2.2.dp,
                                progress = if (prog > 0f) ({ prog }) else null,
                            )
                            PauseGlyph(sizeDp = 15, tint = Color.White)
                        } else {
                            if (prog > 0f) {
                                AppLoader(
                                    size = 32.dp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    strokeWidth = 2.2.dp,
                                    progress = { prog },
                                )
                            }
                            Icon(
                                AppIcons.Download,
                                contentDescription = "Download video",
                                modifier = Modifier.size(18.dp),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
            // Duration & transfer size pill top-start
            val downloadedBytes = videoFile?.downloadedBytes ?: 0L
            val badgeText = buildString {
                if (video.durationSeconds > 0) append(formatMediaDuration(video.durationSeconds))
                val sz = formatFileSize(video.fileSizeBytes)
                if (!isDownloaded && (isDownloading || downloadedBytes > 0L) && video.fileSizeBytes > 0L) {
                    if (isNotEmpty()) append(" · ")
                    append("${formatFileSize(downloadedBytes)} / $sz")
                } else if (sz.isNotEmpty()) {
                    if (isNotEmpty()) append(" · ")
                    append(sz)
                }
            }
            if (badgeText.isNotEmpty()) {
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(7.dp),
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.54f),
                ) {
                    Text(
                        badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            if (video.caption.isBlank()) {
                MetaPill(message, Modifier.align(Alignment.BottomEnd).padding(6.dp), onImage = true)
            }
        }
        if (video.caption.isNotBlank()) {
            Box(Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) { TextWithMeta(video.caption, message, style) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentBody(
    message: Message,
    doc: MessageContent.Document,
    style: BubbleStyle,
    showSender: Boolean,
    selecting: Boolean,
    onSelectClick: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    onOpenDocument: ((Message, localPath: String?) -> Unit)?,
) {
    val fileState = rememberFileState(doc.fileId, autoDownload = false)
    val thumbState = rememberFileState(doc.thumbnailFileId)
    val fileAccess = LocalFileAccess.current
    val scope = rememberCoroutineScope()
    val isDownloaded = fileState?.path != null
    val isDownloading = fileState?.downloading == true && !isDownloaded
    val pdfFirstPage = if (doc.isPdf) rememberPdfFirstPagePreview(fileState?.path) else null
    val clickMod = if (onOpenDocument != null) {
        Modifier.combinedClickable(
            onClick = {
                when {
                    selecting -> onSelectClick()
                    isDownloading -> scope.launch { try { fileAccess?.pause?.invoke(doc.fileId) } catch (_: Exception) {} }
                    else -> onOpenDocument(message, fileState?.path)
                }
            },
            onLongClick = onLongPress,
            onDoubleClick = onDoubleClick,
        )
    } else Modifier

    Column(Modifier.padding(if (doc.isPdf) 4.dp else 10.dp)) {
        if (showSender) {
            Box(Modifier.padding(horizontal = if (doc.isPdf) 8.dp else 2.dp, vertical = 3.dp)) {
                SenderName(message, true, style)
            }
        }
        message.forwardedFrom?.let {
            Box(Modifier.padding(horizontal = if (doc.isPdf) 8.dp else 2.dp, vertical = 2.dp)) {
                ForwardedHeader(it, style.meta)
            }
        }
        message.replyTo?.let {
            Box(Modifier.padding(horizontal = if (doc.isPdf) 6.dp else 0.dp, vertical = 3.dp)) {
                ReplyQuote(it.author, it.preview, style.accent, style.quoteBackground, style.content)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .then(clickMod),
        ) {
            if (doc.isPdf) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (pdfFirstPage != null) Color.White else style.quoteBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        pdfFirstPage != null -> Image(
                            bitmap = pdfFirstPage.first.asImageBitmap(),
                            contentDescription = "PDF preview",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                        thumbState?.path != null -> AsyncImage(
                            model = thumbState.path,
                            contentDescription = "PDF preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        else -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(AppIcons.File, contentDescription = null, modifier = Modifier.size(34.dp), tint = style.accent)
                            Text("PDF Document", style = MaterialTheme.typography.labelMedium, color = style.accent)
                        }
                    }
                    val pageBadge = pdfFirstPage?.second?.let { count ->
                        "PDF · $count ${if (count == 1) "page" else "pages"}"
                    } ?: "PDF"
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFD32F2F),
                    ) {
                        Text(
                            pageBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (doc.isPdf) 8.dp else 0.dp, vertical = if (doc.isPdf) 8.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(if (isDownloaded) RoundedCornerShape(10.dp) else CircleShape)
                        .then(
                            if (!selecting && !isDownloaded) {
                                Modifier.clickable {
                                    scope.launch {
                                        try {
                                            if (isDownloading) fileAccess?.pause?.invoke(doc.fileId)
                                            else fileAccess?.download?.invoke(doc.fileId)
                                        } catch (_: Exception) {}
                                    }
                                }
                            } else Modifier,
                        ),
                    shape = if (isDownloaded) RoundedCornerShape(10.dp) else CircleShape,
                    color = style.quoteBackground,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isDownloading -> {
                                AppLoader(
                                    size = 38.dp,
                                    color = style.accent,
                                    strokeWidth = 2.4.dp,
                                    progress = if ((fileState?.progress ?: 0f) > 0f) ({ fileState!!.progress }) else null,
                                )
                                Icon(AppIcons.Close, contentDescription = "Pause download", modifier = Modifier.size(16.dp), tint = style.accent)
                            }
                            !isDownloaded -> {
                                val partial = fileState?.progress ?: 0f
                                if (partial > 0f) {
                                    AppLoader(
                                        size = 38.dp,
                                        color = style.accent,
                                        strokeWidth = 2.4.dp,
                                        progress = { partial },
                                    )
                                }
                                Icon(AppIcons.Download, contentDescription = "Download file", modifier = Modifier.size(20.dp), tint = style.accent)
                            }
                            !doc.isPdf && thumbState?.path != null -> AsyncImage(
                                model = thumbState.path,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                            )
                            else -> Icon(AppIcons.File, contentDescription = null, modifier = Modifier.size(21.dp), tint = style.accent)
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        doc.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val ext = doc.fileName.substringAfterLast('.', "").uppercase().takeIf { it.isNotBlank() && it.length <= 6 }
                    val sizeText = formatFileSize(doc.fileSizeBytes)
                    val downloadedBytes = fileState?.downloadedBytes ?: 0L
                    val statusHint = when {
                        isDownloading && downloadedBytes > 0L && sizeText.isNotEmpty() ->
                            "${formatFileSize(downloadedBytes)} / $sizeText · Tap to pause"
                        isDownloading -> "Downloading…"
                        !isDownloaded && downloadedBytes > 0L && sizeText.isNotEmpty() ->
                            "${formatFileSize(downloadedBytes)} / $sizeText · Paused"
                        doc.isPdf -> "Tap to preview"
                        isDownloaded -> "Tap to open"
                        else -> "Tap to download"
                    }
                    val details = if (isDownloading || (!isDownloaded && downloadedBytes > 0L)) statusHint
                    else listOfNotNull(sizeText.takeIf { it.isNotEmpty() }, ext, statusHint).joinToString(" · ")
                    Text(
                        details,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.meta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (doc.caption.isNotBlank()) {
            Box(Modifier.padding(horizontal = if (doc.isPdf) 8.dp else 2.dp, vertical = 4.dp)) {
                TextWithMeta(doc.caption, message, style)
            }
        } else {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = if (doc.isPdf) 8.dp else 0.dp, vertical = 2.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                MessageMeta(message, style.meta)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoBody(
    message: Message,
    photo: MessageContent.Photo,
    style: BubbleStyle,
    showSender: Boolean,
    selecting: Boolean,
    onSelectClick: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    onOpenPhoto: ((Message) -> Unit)?,
) {
    Column(Modifier.padding(3.dp)) {
        if (showSender) Box(Modifier.padding(horizontal = 9.dp, vertical = 4.dp)) { SenderName(message, true, style) }
        message.forwardedFrom?.let {
            Box(Modifier.padding(horizontal = 9.dp, vertical = 2.dp)) { ForwardedHeader(it, style.meta) }
        }
        message.replyTo?.let {
            Box(Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) { ReplyQuote(it.author, it.preview, style.accent, style.quoteBackground, style.content) }
        }
        Box(
            modifier = if (onOpenPhoto != null) {
                Modifier.combinedClickable(
                    onClick = { if (selecting) onSelectClick() else onOpenPhoto(message) },
                    onLongClick = onLongPress,
                    onDoubleClick = onDoubleClick,
                )
            } else {
                Modifier
            },
        ) {
            PhotoContent(
                fileId = photo.fileId,
                width = photo.width,
                height = photo.height,
                thumbnailFileId = photo.thumbnailFileId,
                miniThumbnail = photo.miniThumbnail,
            )
            if (photo.caption.isBlank()) MetaPill(message, Modifier.align(Alignment.BottomEnd).padding(6.dp), onImage = true)
        }
        if (photo.caption.isNotBlank()) {
            Box(Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) { TextWithMeta(photo.caption, message, style) }
        }
    }
}

@Composable
private fun ForwardedHeader(from: String?, color: Color) {
    if (from.isNullOrBlank()) return
    Row(
        modifier = Modifier.padding(bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(AppIcons.Forward, contentDescription = null, modifier = Modifier.size(13.dp), tint = color)
        Text(
            "Forwarded from $from",
            style = MaterialTheme.typography.labelSmall,
            fontStyle = FontStyle.Italic,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SenderName(message: Message, show: Boolean, style: BubbleStyle) {
    val name = message.senderName
    if (!show || name == null) return
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    // A stable colour per person, so a busy group is easy to scan.
    val hue = (name.hashCode().toLong().and(0x7FFFFFFF) % 360).toFloat()
    Text(
        name,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = Color.hsv(hue, if (dark) 0.45f else 0.65f, if (dark) 0.95f else 0.62f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(bottom = 2.dp),
    )
}

/**
 * Text with the time and delivery mark at the bottom-end, on the last line when it fits and on a new line when
 * it doesn't. An inline placeholder reserves the space inside the text, the real meta is drawn over it.
 */
@Composable
private fun TextWithMeta(text: String, message: Message, style: BubbleStyle, italic: Boolean = false) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val metaStyle = MaterialTheme.typography.labelSmall
    val metaWidth = remember(message.date, message.isEdited, message.isPinned, message.isOutgoing, metaStyle) {
        val label = metaLabel(message)
        val textWidth = with(density) { measurer.measure(label, metaStyle).size.width.toDp() }
        textWidth + (if (message.isPinned) 15.dp else 0.dp) + (if (message.isOutgoing) 20.dp else 0.dp) + 10.dp
    }
    val annotated = remember(text, metaWidth, style.accent) {
        buildAnnotatedString {
            appendLinkified(text, style.accent)
            append(" ")
            appendInlineContent("meta", "[meta]")
        }
    }
    val placeholder = with(density) { mapOf("meta" to InlineTextContent(Placeholder(metaWidth.toSp(), 14.sp, PlaceholderVerticalAlign.Bottom)) {}) }
    Box {
        Text(annotated, inlineContent = placeholder, style = MaterialTheme.typography.bodyLarge, fontStyle = if (italic) FontStyle.Italic else null)
        MessageMeta(message, style.meta, Modifier.align(Alignment.BottomEnd))
    }
}

private fun linkifiedText(text: String, linkColor: Color) = buildAnnotatedString {
    appendLinkified(text, linkColor)
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.appendLinkified(text: String, linkColor: Color) {
    val matcher = Patterns.WEB_URL.matcher(text)
    var last = 0
    while (matcher.find()) {
        val start = matcher.start()
        val end = matcher.end()
        if (start > last) append(text.substring(last, start))
        val raw = text.substring(start, end)
        val url = if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) raw else "https://$raw"
        withLink(
            LinkAnnotation.Url(
                url = url,
                styles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
            ),
        ) {
            append(raw)
        }
        last = end
    }
    if (last < text.length) append(text.substring(last))
}

internal fun extractFirstUrl(text: String): String? {
    val matcher = Patterns.WEB_URL.matcher(text)
    if (!matcher.find()) return null
    val raw = matcher.group()
    return if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) raw else "https://$raw"
}

private fun hostOfUrl(url: String): String? =
    runCatching { URI(if (url.startsWith("http")) url else "https://$url").host?.removePrefix("www.") }.getOrNull()

private fun fallbackUrlPreview(url: String): UrlPreview = UrlPreview(
    url = url,
    displayUrl = url.removePrefix("https://").removePrefix("http://"),
    siteName = hostOfUrl(url),
    title = null,
    description = null,
    thumbnailFileId = null,
)

private fun metaLabel(m: Message) = if (m.isEdited) "edited ${formatMessageTime(m.date)}" else formatMessageTime(m.date)

@Composable
private fun MessageMeta(message: Message, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        if (message.isPinned) Icon(AppIcons.Pin, contentDescription = "Pinned", modifier = Modifier.size(12.dp), tint = color)
        Text(metaLabel(message), style = MaterialTheme.typography.labelSmall, color = color)
        if (message.isOutgoing) MessageStatusMark(message.status, color, MaterialTheme.colorScheme.error, size = 15.dp)
    }
}

/** A small rounded chip with the time, for messages that have no bubble to put it in (big emoji, photos). */
@Composable
private fun MetaPill(message: Message, modifier: Modifier = Modifier, onImage: Boolean = false) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (onImage) Color.Black.copy(alpha = 0.45f) else greyPageCardColor(),
    ) {
        Box(Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
            MessageMeta(message, if (onImage) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ReplyQuote(author: String?, preview: String, accent: Color, background: Color, textColor: Color) {
    Row(
        Modifier.padding(vertical = 3.dp).clip(RoundedCornerShape(8.dp)).background(background).height(IntrinsicSize.Min),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(accent))
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            author?.let { Text(it, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accent, maxLines = 1) }
            Text(preview, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = textColor.copy(alpha = 0.85f))
        }
    }
}
