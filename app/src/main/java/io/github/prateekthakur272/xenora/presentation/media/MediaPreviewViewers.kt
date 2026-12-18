package io.github.prateekthakur272.xenora.presentation.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.view.TextureView
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import coil3.compose.AsyncImage
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal fun formatMediaDuration(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
    else String.format(Locale.US, "%d:%02d", m, sec)
}

internal fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

/**
 * Renders the first page of a local PDF file (and reads its total page count) off the UI thread.
 * Returns `null` if the file isn't readable or cannot be rendered by Android's [PdfRenderer].
 */
@Composable
internal fun rememberPdfFirstPagePreview(filePath: String?): Pair<Bitmap, Int>? {
    val state by produceState<Pair<Bitmap, Int>?>(initialValue = null, key1 = filePath) {
        if (filePath.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            renderPdfPage(File(filePath), pageIndex = 0, targetWidthPx = 640)
        }
    }
    return state
}

private fun renderPdfPage(file: File, pageIndex: Int, targetWidthPx: Int): Pair<Bitmap, Int>? {
    if (!file.exists()) return null
    return runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0 || pageIndex !in 0 until renderer.pageCount) return@use null
                renderer.openPage(pageIndex).use { page ->
                    val ratio = page.height.toFloat() / page.width.coerceAtLeast(1)
                    val w = targetWidthPx.coerceAtLeast(120)
                    val h = (w * ratio).toInt().coerceAtLeast(120)
                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap to renderer.pageCount
                }
            }
        }
    }.getOrNull()
}

/** Clean translucent Play glyph drawn natively so video previews match the app's rounded stroke icons. */
@Composable
internal fun PlayGlyph(sizeDp: Int = 24, tint: Color = Color.White) {
    androidx.compose.foundation.Canvas(Modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.20f)
            lineTo(w * 0.82f, h * 0.50f)
            lineTo(w * 0.28f, h * 0.80f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
internal fun PauseGlyph(sizeDp: Int = 24, tint: Color = Color.White) {
    androidx.compose.foundation.Canvas(Modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.22f),
            end = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.78f),
            strokeWidth = w * 0.14f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.22f),
            end = androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.78f),
            strokeWidth = w * 0.14f,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Reusable in-app video playback page powered by Media3 [ExoPlayer] + [TdLibDataSource], allowing
 * immediate streaming playback without waiting for the entire video to download, plus Telegram-style
 * transport controls (`-10s`, Play/Pause, `+10s`), speed/mute, scrubber, and double-tap seek pulses.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun VideoPlayerPage(
    fileId: Int,
    thumbnailFileId: Int?,
    miniThumbnail: ByteArray? = null,
    durationHintSeconds: Int = 0,
    isCurrentPage: Boolean,
    showControls: Boolean,
    isMuted: Boolean,
    playbackSpeed: Float,
    caption: String?,
    onToggleControls: () -> Unit,
    onBumpInteraction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val fileAccess = LocalFileAccess.current
    val file = rememberFileState(fileId, autoDownload = false)
    val thumb = rememberFileState(thumbnailFileId)
    val path = file?.path

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var hasRenderedFrame by remember { mutableStateOf(false) }
    var streamError by remember { mutableStateOf<String?>(null) }
    var showRemaining by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf((durationHintSeconds * 1000).coerceAtLeast(0)) }
    var positionMs by remember { mutableIntStateOf(0) }
    var scrubbing by remember { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }
    var seekPulse by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var userPaused by remember { mutableStateOf(false) }
    var prepareRetryTick by remember { mutableIntStateOf(0) }

    val exoPlayer = remember(fileId, context) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(2_500, 15_000, 1_000, 2_000)
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> isBuffering = true
                    Player.STATE_READY -> {
                        isBuffering = false
                        streamError = null
                        val d = exoPlayer.duration
                        if (d > 0) durationMs = d.toInt()
                    }
                    Player.STATE_ENDED -> {
                        isPlaying = false
                        isBuffering = false
                        val d = exoPlayer.duration
                        if (d > 0) durationMs = d.toInt()
                        positionMs = durationMs
                        if (!showControls) onToggleControls()
                    }
                    else -> isBuffering = false
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspectRatio = ((videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat())
                        .coerceIn(0.25f, 4f)
                }
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFrame = true
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                streamError = error.localizedMessage ?: "Couldn't play video"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val initialLocalPath = remember(fileId) { file?.path ?: fileAccess?.peek(fileId)?.path }
    LaunchedEffect(exoPlayer, fileId, initialLocalPath, fileAccess, prepareRetryTick) {
        streamError = null
        val localFile = initialLocalPath ?: file?.path
        when {
            localFile != null -> {
                exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(localFile))))
                exoPlayer.prepare()
            }
            fileAccess?.stream != null -> {
                val streamSource = ProgressiveMediaSource.Factory(TdLibDataSource.Factory(fileAccess))
                    .createMediaSource(MediaItem.fromUri(tdStreamUri(fileId)))
                exoPlayer.setMediaSource(streamSource)
                exoPlayer.prepare()
            }
            else -> {
                fileAccess?.download?.let { dl -> runCatching { dl(fileId) } }
            }
        }
    }

    // Fallback when neither localPath nor stream factory existed initially, once download finishes
    LaunchedEffect(path) {
        if (initialLocalPath == null && fileAccess?.stream == null && path != null) {
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            exoPlayer.prepare()
        }
    }

    LaunchedEffect(exoPlayer, isMuted, playbackSpeed) {
        exoPlayer.volume = if (isMuted) 0f else 1f
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(exoPlayer, isCurrentPage) {
        if (isCurrentPage) {
            if (!userPaused) exoPlayer.playWhenReady = true
        } else {
            exoPlayer.playWhenReady = false
            exoPlayer.pause()
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.playbackState == Player.STATE_ENDED) {
            exoPlayer.seekTo(0)
            userPaused = false
            exoPlayer.playWhenReady = true
            exoPlayer.play()
        } else if (exoPlayer.isPlaying || exoPlayer.playWhenReady) {
            userPaused = true
            exoPlayer.playWhenReady = false
            exoPlayer.pause()
        } else {
            userPaused = false
            exoPlayer.playWhenReady = true
            exoPlayer.play()
        }
        onBumpInteraction()
    }

    fun seekBy(deltaMs: Int, label: String, isRight: Boolean) {
        val maxDur = durationMs.takeIf { it > 0 } ?: exoPlayer.duration.toInt().coerceAtLeast(0)
        val cur = exoPlayer.currentPosition.toInt().coerceAtLeast(0)
        val target = (cur + deltaMs).coerceIn(0, maxDur.coerceAtLeast(0))
        exoPlayer.seekTo(target.toLong())
        positionMs = target
        seekPulse = label to isRight
        onBumpInteraction()
    }

    LaunchedEffect(seekPulse) {
        if (seekPulse != null) {
            delay(650)
            seekPulse = null
        }
    }

    LaunchedEffect(exoPlayer, isCurrentPage) {
        while (isCurrentPage) {
            if (!scrubbing) {
                val d = exoPlayer.duration
                if (d > 0) durationMs = d.toInt()
                positionMs = exoPlayer.currentPosition.toInt().coerceAtLeast(0)
                isPlaying = exoPlayer.isPlaying
            }
            delay(250)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(durationMs, positionMs) {
                detectTapGestures(
                    onTap = { onToggleControls() },
                    onDoubleTap = { tap ->
                        if (containerSize.width <= 0) return@detectTapGestures
                        val ratio = tap.x / containerSize.width.toFloat()
                        when {
                            ratio < 0.35f -> seekBy(-10_000, "-10s", false)
                            ratio > 0.65f -> seekBy(10_000, "+10s", true)
                            else -> togglePlayPause()
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val boxRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
            val videoBoxModifier = if (videoAspectRatio > boxRatio) {
                Modifier.fillMaxWidth().aspectRatio(videoAspectRatio)
            } else {
                Modifier.fillMaxHeight().aspectRatio(videoAspectRatio)
            }
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).also { tv -> exoPlayer.setVideoTextureView(tv) }
                },
                modifier = videoBoxModifier,
            )
        }

        if (!hasRenderedFrame) {
            val thumbPath = thumb?.path
            when {
                thumbPath != null -> AsyncImage(
                    model = thumbPath,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                miniThumbnail != null -> AsyncImage(
                    model = miniThumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().blur(10.dp),
                )
            }
        }

        if (isBuffering && streamError == null) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.52f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AppLoader(size = 34.dp, color = Color.White, strokeWidth = 2.6.dp)
                }
            }
        }

        streamError?.let { msg ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Text(msg, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { prepareRetryTick++ }) {
                    Text("Retry")
                }
            }
        }

        seekPulse?.let { (label, isRight) ->
            Surface(
                modifier = Modifier
                    .align(if (isRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 42.dp),
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.65f),
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = showControls && streamError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                ) {
                    Surface(
                        onClick = { seekBy(-10_000, "-10s", false) },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("-10", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Surface(
                        onClick = { togglePlayPause() },
                        modifier = Modifier.size(66.dp),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isPlaying) PauseGlyph(sizeDp = 28) else PlayGlyph(sizeDp = 30)
                        }
                    }
                    Surface(
                        onClick = { seekBy(10_000, "+10s", true) },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("+10", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))))
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!caption.isNullOrBlank()) {
                        Text(
                            caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (durationMs > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                formatMediaDuration(positionMs / 1000),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                            Slider(
                                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                                onValueChange = {
                                    scrubbing = true
                                    positionMs = it.toInt()
                                },
                                onValueChangeFinished = {
                                    exoPlayer.seekTo(positionMs.toLong())
                                    scrubbing = false
                                    onBumpInteraction()
                                },
                                valueRange = 0f..durationMs.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.32f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            val rightTime = if (showRemaining) {
                                "-${formatMediaDuration(((durationMs - positionMs).coerceAtLeast(0)) / 1000)}"
                            } else {
                                formatMediaDuration(durationMs / 1000)
                            }
                            Text(
                                rightTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        showRemaining = !showRemaining
                                        onBumpInteraction()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen video player backed by TDLib file download and [VideoPlayerPage].
 */
@Composable
fun FullScreenVideoViewer(
    fileId: Int,
    fileName: String,
    title: String? = null,
    subtitle: String? = null,
    caption: String? = null,
    onDismiss: () -> Unit,
) {
    FullScreenMediaViewer(
        items = listOf(
            MediaViewerItem.Video(
                fileId = fileId,
                fileName = fileName,
                title = title,
                subtitle = subtitle,
                caption = caption,
            ),
        ),
        initialIndex = 0,
        onDismiss = onDismiss,
    )
}

/**
 * Full-screen in-app PDF viewer rendered page-by-page using Android's native [PdfRenderer],
 * with Share, Save to Downloads, and external viewer fallback.
 */
@Composable
fun FullScreenPdfViewer(
    fileId: Int,
    fileName: String,
    title: String? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fileAccess = LocalFileAccess.current
    val file = rememberFileState(fileId)
    val path = file?.path
    val listState = rememberLazyListState()

    var rendererState by remember { mutableStateOf<PdfDocumentHandle?>(null) }
    var loadError by remember { mutableStateOf(false) }

    DisposableEffect(path) {
        if (path == null) {
            onDispose {}
        } else {
            val handle = runCatching {
                val pfd = ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                PdfDocumentHandle(pfd, renderer)
            }.getOrNull()
            rendererState = handle
            loadError = handle == null
            onDispose {
                handle?.close()
                if (rendererState === handle) rendererState = null
            }
        }
    }

    val currentPage by remember(rendererState) {
        derivedStateOf { (listState.firstVisibleItemIndex + 1).coerceAtLeast(1) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler(onBack = onDismiss)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141619)),
        ) {
            // Top bar
            Surface(
                color = Color(0xFF1C1F24),
                contentColor = Color.White,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(AppIcons.Back, contentDescription = "Close", tint = Color.White)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            fileName.ifBlank { title ?: "PDF Document" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val count = rendererState?.pageCount ?: 0
                        if (count > 0) {
                            Text(
                                "Page $currentPage of $count",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }
                    }
                    if (path != null) {
                        IconButton(onClick = { shareLocalFile(context, path, "application/pdf", "Share PDF") }) {
                            Icon(AppIcons.Share, contentDescription = "Share PDF", tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val ok = saveFileToDownloads(context, path, fileName, "application/pdf")
                                    Toast.makeText(
                                        context,
                                        if (ok) "Saved to Downloads" else "Couldn't save PDF",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        ) {
                            Icon(AppIcons.Download, contentDescription = "Save to Downloads", tint = Color.White)
                        }
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                val doc = rendererState
                when {
                    path == null -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (file?.failed == true) {
                            Text("Couldn't download PDF", color = Color.White.copy(alpha = 0.85f))
                        } else {
                            val downloading = file?.downloading == true
                            Surface(
                                onClick = {
                                    scope.launch {
                                        try {
                                            if (downloading) fileAccess?.pause?.invoke(fileId)
                                            else fileAccess?.download?.invoke(fileId)
                                        } catch (_: Exception) {}
                                    }
                                },
                                modifier = Modifier.size(60.dp),
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    val prog = file?.progress ?: 0f
                                    AppLoader(
                                        size = 50.dp,
                                        color = Color.White,
                                        strokeWidth = 2.8.dp,
                                        progress = if (prog > 0f || !downloading) ({ prog }) else null,
                                    )
                                    Icon(
                                        if (downloading) AppIcons.Close else AppIcons.Download,
                                        contentDescription = if (downloading) "Pause download" else "Resume download",
                                        modifier = Modifier.size(22.dp),
                                        tint = Color.White,
                                    )
                                }
                            }
                            val label = when {
                                downloading && (file?.progress ?: 0f) > 0f -> "Downloading ${(file!!.progress * 100).toInt()}% · Tap to pause"
                                downloading -> "Downloading… · Tap to pause"
                                (file?.downloadedBytes ?: 0L) > 0L -> "Paused (${formatFileSize(file!!.downloadedBytes)}) · Tap to resume"
                                else -> "Tap to download"
                            }
                            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                    loadError || doc == null -> Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "Couldn't render this PDF inside the app (it may be password-protected).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Button(onClick = { openLocalFileExternally(context, path, "application/pdf", fileName) }) {
                            Text("Open in external app")
                        }
                    }
                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(doc.pageCount, key = { it }) { pageIdx ->
                            PdfRenderedPageCard(doc = doc, pageIndex = pageIdx)
                        }
                    }
                }
            }
        }
    }
}

private class PdfDocumentHandle(
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
) {
    val pageCount: Int = renderer.pageCount
    private val mutex = Mutex()

    suspend fun render(pageIndex: Int, targetWidthPx: Int = 1240): Bitmap? = mutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                renderer.openPage(pageIndex).use { page ->
                    val ratio = page.height.toFloat() / page.width.coerceAtLeast(1)
                    val w = targetWidthPx
                    val h = (w * ratio).toInt().coerceAtLeast(120)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }.getOrNull()
        }
    }

    fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}

@Composable
private fun PdfRenderedPageCard(doc: PdfDocumentHandle, pageIndex: Int) {
    val bitmap by produceState<Bitmap?>(initialValue = null, doc, pageIndex) {
        value = doc.render(pageIndex)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 2.dp,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(0.75f),
                contentAlignment = Alignment.Center,
            ) {
                AppLoader(size = 28.dp)
            }
        }
    }
}

internal fun openLocalFileExternally(
    context: Context,
    path: String,
    mimeType: String,
    fileName: String,
) {
    val source = File(path)
    if (!source.exists()) {
        Toast.makeText(context, "File isn't ready yet", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val safeName = fileName.ifBlank { source.name }
        val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val copy = File(shareDir, safeName)
        source.copyTo(copy, overwrite = true)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
        val resolvedMime = mimeType.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(copy.extension.lowercase())
            ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, resolvedMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, safeName))
    } catch (_: Exception) {
        Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
    }
}

internal fun shareLocalFile(context: Context, path: String, mimeType: String, chooserTitle: String) {
    val source = File(path)
    if (!source.exists()) {
        Toast.makeText(context, "File isn't ready yet", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val ext = source.extension.ifBlank { "bin" }
        val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val copy = File(shareDir, "xenora_${System.currentTimeMillis()}.$ext")
        source.copyTo(copy, overwrite = true)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    } catch (_: Exception) {
        Toast.makeText(context, "Couldn't share file", Toast.LENGTH_SHORT).show()
    }
}

internal suspend fun saveVideoToGallery(context: Context, path: String, fileName: String): Boolean = withContext(Dispatchers.IO) {
    val source = File(path)
    if (!source.exists()) return@withContext false
    runCatching {
        val ext = source.extension.ifBlank { "mp4" }
        val name = fileName.ifBlank { "Xenora_${System.currentTimeMillis()}.$ext" }
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/$ext")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Xenora")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } } ?: return@withContext false
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Xenora").apply { mkdirs() }
            val dest = File(dir, name)
            source.copyTo(dest, overwrite = true)
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/$ext")
                put(MediaStore.Video.Media.DATA, dest.absolutePath)
            }
            resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        }
        true
    }.getOrDefault(false)
}

private suspend fun saveFileToDownloads(context: Context, path: String, fileName: String, mimeType: String): Boolean = withContext(Dispatchers.IO) {
    val source = File(path)
    if (!source.exists()) return@withContext false
    runCatching {
        val name = fileName.ifBlank { "Xenora_${System.currentTimeMillis()}.pdf" }
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } } ?: return@withContext false
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }
            val dest = File(dir, name)
            source.copyTo(dest, overwrite = true)
        }
        true
    }.getOrDefault(false)
}
