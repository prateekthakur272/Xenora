package io.github.prateekthakur272.xenora.presentation.media

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A single photo displayed inside [FullScreenImageViewer]. */
data class ImageViewerItem(
    val fileId: Int,
    val title: String? = null,
    val subtitle: String? = null,
    val caption: String? = null,
)

/** Unified item for the in-app chat media gallery supporting both photos and videos. */
sealed interface MediaViewerItem {
    val fileId: Int
    val title: String?
    val subtitle: String?
    val caption: String?

    data class Photo(
        override val fileId: Int,
        val thumbnailFileId: Int? = null,
        val miniThumbnail: ByteArray? = null,
        override val title: String? = null,
        override val subtitle: String? = null,
        override val caption: String? = null,
    ) : MediaViewerItem {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Photo) return false
            return fileId == other.fileId &&
                thumbnailFileId == other.thumbnailFileId &&
                miniThumbnail.contentEquals(other.miniThumbnail) &&
                title == other.title &&
                subtitle == other.subtitle &&
                caption == other.caption
        }

        override fun hashCode(): Int {
            var result = fileId
            result = 31 * result + (thumbnailFileId ?: 0)
            result = 31 * result + (miniThumbnail?.contentHashCode() ?: 0)
            result = 31 * result + (title?.hashCode() ?: 0)
            result = 31 * result + (subtitle?.hashCode() ?: 0)
            result = 31 * result + (caption?.hashCode() ?: 0)
            return result
        }
    }

    data class Video(
        override val fileId: Int,
        val fileName: String,
        val thumbnailFileId: Int? = null,
        val miniThumbnail: ByteArray? = null,
        val durationSeconds: Int = 0,
        override val title: String? = null,
        override val subtitle: String? = null,
        override val caption: String? = null,
    ) : MediaViewerItem {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Video) return false
            return fileId == other.fileId &&
                fileName == other.fileName &&
                thumbnailFileId == other.thumbnailFileId &&
                miniThumbnail.contentEquals(other.miniThumbnail) &&
                durationSeconds == other.durationSeconds &&
                title == other.title &&
                subtitle == other.subtitle &&
                caption == other.caption
        }

        override fun hashCode(): Int {
            var result = fileId
            result = 31 * result + fileName.hashCode()
            result = 31 * result + (thumbnailFileId ?: 0)
            result = 31 * result + (miniThumbnail?.contentHashCode() ?: 0)
            result = 31 * result + durationSeconds
            result = 31 * result + (title?.hashCode() ?: 0)
            result = 31 * result + (subtitle?.hashCode() ?: 0)
            result = 31 * result + (caption?.hashCode() ?: 0)
            return result
        }
    }
}

/**
 * Full-screen edge-to-edge photo viewer, delegating to [FullScreenMediaViewer].
 */
@Composable
fun FullScreenImageViewer(
    items: List<ImageViewerItem>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit,
) {
    FullScreenMediaViewer(
        items = items.map {
            MediaViewerItem.Photo(
                fileId = it.fileId,
                title = it.title,
                subtitle = it.subtitle,
                caption = it.caption,
            )
        },
        initialIndex = initialIndex,
        onDismiss = onDismiss,
    )
}

/**
 * Unified full-screen edge-to-edge in-app media viewer for photos and videos: supports swiping
 * across all chat media, photo pinch/double-tap zoom + pan + swipe-down-to-dismiss, inline video
 * transport controls (`-10s`, Play/Pause, `+10s`, speed, mute, scrub bar), and Share / Save actions.
 */
@Composable
fun FullScreenMediaViewer(
    items: List<MediaViewerItem>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit,
) {
    if (items.isEmpty()) return
    val context = LocalContext.current
    val fileAccess = LocalFileAccess.current
    val scope = rememberCoroutineScope()
    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial) { items.size }

    var showChrome by remember { mutableStateOf(true) }
    var pageZoomed by remember { mutableStateOf(false) }
    var dragDismissProgress by remember { mutableFloatStateOf(0f) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var interactionTick by remember { mutableIntStateOf(0) }
    val speedOptions = remember { listOf(0.5f, 1f, 1.25f, 1.5f, 2f) }

    val currentItem = items[pagerState.currentPage]
    val activeFile = rememberFileState(
        fileId = currentItem.fileId,
        autoDownload = currentItem is MediaViewerItem.Photo,
    )
    val activePath = activeFile?.path

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BackHandler(onBack = onDismiss)

        val backdropAlpha = (1f - dragDismissProgress * 0.6f).coerceIn(0.25f, 1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAlpha)),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = items.size > 1 && !pageZoomed,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val isCurrent = page == pagerState.currentPage
                when (val item = items[page]) {
                    is MediaViewerItem.Photo -> ZoomablePhotoPage(
                        fileId = item.fileId,
                        thumbnailFileId = item.thumbnailFileId,
                        miniThumbnail = item.miniThumbnail,
                        isCurrentPage = isCurrent,
                        onZoomChanged = { zoomed -> if (isCurrent) pageZoomed = zoomed },
                        onDragProgress = { progress -> if (isCurrent) dragDismissProgress = progress },
                        onTap = { showChrome = !showChrome },
                        onDismiss = onDismiss,
                    )
                    is MediaViewerItem.Video -> VideoPlayerPage(
                        fileId = item.fileId,
                        thumbnailFileId = item.thumbnailFileId,
                        miniThumbnail = item.miniThumbnail,
                        durationHintSeconds = item.durationSeconds,
                        isCurrentPage = isCurrent,
                        showControls = showChrome,
                        isMuted = isMuted,
                        playbackSpeed = playbackSpeed,
                        caption = item.caption,
                        onToggleControls = {
                            showChrome = !showChrome
                            if (showChrome) interactionTick++
                        },
                        onBumpInteraction = { interactionTick++ },
                    )
                }
            }

            AnimatedVisibility(
                visible = showChrome && dragDismissProgress < 0.05f,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                            ),
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(AppIcons.Back, contentDescription = "Close", tint = Color.White)
                        }
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        ) {
                            val titleText = currentItem.title?.takeIf { it.isNotBlank() }
                                ?: if (items.size > 1) "${pagerState.currentPage + 1} of ${items.size}"
                                else if (currentItem is MediaViewerItem.Video) "Video" else "Photo"
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitleText = buildString {
                                currentItem.subtitle?.takeIf { it.isNotBlank() }?.let { append(it) }
                                if (items.size > 1 && !currentItem.title.isNullOrBlank()) {
                                    if (isNotEmpty()) append(" · ")
                                    append("${pagerState.currentPage + 1} of ${items.size}")
                                }
                            }
                            if (subtitleText.isNotEmpty()) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (currentItem is MediaViewerItem.Video) {
                            Surface(
                                onClick = {
                                    val nextIdx = (speedOptions.indexOfFirst { it == playbackSpeed } + 1) % speedOptions.size
                                    playbackSpeed = speedOptions[nextIdx]
                                    interactionTick++
                                },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.padding(end = 4.dp),
                            ) {
                                val speedLabel = if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}x" else "${playbackSpeed}x"
                                Text(
                                    speedLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    interactionTick++
                                },
                            ) {
                                Icon(
                                    if (isMuted) AppIcons.Mute else AppIcons.Unmute,
                                    contentDescription = if (isMuted) "Unmute" else "Mute",
                                    tint = Color.White,
                                )
                            }
                            if (activePath == null) {
                                val isDownloading = activeFile?.downloading == true
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            runCatching {
                                                if (isDownloading) fileAccess?.pause?.invoke(currentItem.fileId)
                                                else fileAccess?.download?.invoke(currentItem.fileId)
                                            }
                                        }
                                    },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val prog = activeFile?.progress ?: 0f
                                        if (isDownloading) {
                                            AppLoader(
                                                size = 24.dp,
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                progress = if (prog > 0f) ({ prog }) else null,
                                            )
                                        }
                                        Icon(
                                            if (isDownloading) AppIcons.Close else AppIcons.Download,
                                            contentDescription = if (isDownloading) "Pause download" else "Download video",
                                            tint = Color.White,
                                            modifier = Modifier.size(if (isDownloading) 14.dp else 22.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (activePath != null) {
                            IconButton(
                                onClick = {
                                    if (currentItem is MediaViewerItem.Video) {
                                        shareLocalFile(context, activePath, "video/*", "Share video")
                                    } else {
                                        shareLocalFile(context, activePath, "image/*", "Share photo")
                                    }
                                },
                            ) {
                                Icon(AppIcons.Share, contentDescription = "Share", tint = Color.White)
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val ok = if (currentItem is MediaViewerItem.Video) {
                                            saveVideoToGallery(context, activePath, currentItem.fileName)
                                        } else {
                                            saveImageToGallery(context, activePath)
                                        }
                                        Toast.makeText(
                                            context,
                                            if (ok) "Saved to gallery" else "Couldn't save media",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                            ) {
                                Icon(AppIcons.Download, contentDescription = "Save to gallery", tint = Color.White)
                            }
                        }
                    }
                }
            }

            if (currentItem is MediaViewerItem.Photo) {
                val caption = currentItem.caption?.takeIf { it.isNotBlank() }
                AnimatedVisibility(
                    visible = showChrome && caption != null && dragDismissProgress < 0.05f,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    if (caption != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                                    ),
                                )
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                        ) {
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomablePhotoPage(
    fileId: Int,
    thumbnailFileId: Int?,
    miniThumbnail: ByteArray?,
    isCurrentPage: Boolean,
    onZoomChanged: (Boolean) -> Unit,
    onDragProgress: (Float) -> Unit,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
) {
    val file = rememberFileState(fileId)
    val thumb = rememberFileState(thumbnailFileId)
    val path = file?.path
    val thumbPath = thumb?.path
    val dismissThresholdPx = with(LocalDensity.current) { 140.dp.toPx() }
    val scope = rememberCoroutineScope()

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val dismissOffsetY = remember { Animatable(0f) }

    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage && scale != 1f) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.02f)
    }

    fun clampOffset(raw: Offset, targetScale: Float): Offset {
        if (targetScale <= 1f || containerSize == IntSize.Zero) return Offset.Zero
        val maxX = ((targetScale - 1f) * containerSize.width) / 2f
        val maxY = ((targetScale - 1f) * containerSize.height) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(path) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tap ->
                        if (path == null) return@detectTapGestures
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            val nextScale = 2.5f
                            val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                            val rawOffset = (center - tap) * (nextScale - 1f)
                            scale = nextScale
                            offset = clampOffset(rawOffset, nextScale)
                        }
                    },
                )
            }
            .pointerInput(path) {
                if (path == null) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var draggingVertically = false
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            draggingVertically = false
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                            scale = nextScale
                            offset = clampOffset(offset + panChange, nextScale)
                            event.changes.forEach { it.consume() }
                        } else if (pressedCount == 1) {
                            val pan = event.calculatePan()
                            if (scale > 1.02f) {
                                offset = clampOffset(offset + pan, scale)
                                event.changes.forEach { it.consume() }
                            } else {
                                if (!draggingVertically && abs(pan.y) > abs(pan.x) * 1.25f && abs(pan.y) > 4f) {
                                    draggingVertically = true
                                }
                                if (draggingVertically) {
                                    val nextY = dismissOffsetY.value + pan.y
                                    scope.launch { dismissOffsetY.snapTo(nextY) }
                                    onDragProgress((abs(nextY) / (dismissThresholdPx * 2f)).coerceIn(0f, 1f))
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    if (draggingVertically) {
                        if (abs(dismissOffsetY.value) >= dismissThresholdPx) {
                            onDragProgress(0f)
                            onDismiss()
                        } else {
                            scope.launch {
                                dismissOffsetY.animateTo(0f)
                                onDragProgress(0f)
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (path != null) {
            AsyncImage(
                model = path,
                contentDescription = "Full screen photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y + dismissOffsetY.value
                    },
            )
        } else {
            when {
                thumbPath != null -> AsyncImage(
                    model = thumbPath,
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().blur(4.dp),
                )
                miniThumbnail != null -> AsyncImage(
                    model = miniThumbnail,
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().blur(10.dp),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (file?.failed == true && thumbPath == null && miniThumbnail == null) {
                    Text(
                        "Couldn't load photo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                } else if (file?.downloading == true && file.progress > 0f) {
                    AppLoader(size = 40.dp, color = Color.White, progress = { file.progress })
                } else {
                    AppLoader(size = 40.dp, color = Color.White)
                }
            }
        }
    }
}

private suspend fun saveImageToGallery(context: Context, path: String): Boolean = withContext(Dispatchers.IO) {
    val source = File(path)
    if (!source.exists()) return@withContext false
    runCatching {
        val ext = source.extension.ifBlank { "jpg" }
        val mime = when (ext.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
        val filename = "Xenora_${System.currentTimeMillis()}.$ext"
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Xenora")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } } ?: return@withContext false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Xenora").apply { mkdirs() }
            val dest = File(dir, filename)
            source.copyTo(dest, overwrite = true)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.DATA, dest.absolutePath)
            }
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        }
        true
    }.getOrDefault(false)
}
