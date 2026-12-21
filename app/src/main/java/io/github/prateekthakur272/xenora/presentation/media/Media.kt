package io.github.prateekthakur272.xenora.presentation.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.prateekthakur272.xenora.domain.model.FileState
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import io.github.prateekthakur272.xenora.presentation.common.AvatarPlaceholder
import io.github.prateekthakur272.xenora.presentation.common.SavedMessagesAvatar
import io.github.prateekthakur272.xenora.domain.usecase.DownloadFile
import io.github.prateekthakur272.xenora.domain.usecase.ObserveFile
import io.github.prateekthakur272.xenora.domain.usecase.PauseFileDownload
import io.github.prateekthakur272.xenora.domain.usecase.StreamFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach

/**
 * What composables need to show remote files. Provided once at the root.
 *
 * It remembers the last state it saw for each file. A screen that is rebuilt (for instance the chat list when you
 * pick a chat on a tablet) can then start from "already downloaded" instead of "unknown", so avatars don't flash
 * back to their placeholder while the real state is looked up again.
 */
class FileAccess(
    private val observeFile: ObserveFile,
    val download: DownloadFile,
    val pause: PauseFileDownload? = null,
    val stream: StreamFile? = null,
) {
    private val known = java.util.concurrent.ConcurrentHashMap<Int, FileState>()

    fun observe(id: Int): Flow<FileState> = observeFile(id).onEach { known[id] = it }

    /** The last state seen for [id], or null if it has not been observed yet. */
    fun peek(id: Int): FileState? = known[id]
}

val LocalFileAccess = compositionLocalOf<FileAccess?> { null }

/**
 * Observes [fileId] and optionally starts its download when [autoDownload] is true.
 * Full videos and documents pass `autoDownload = false` in message bubbles so scrolling never
 * downloads large files until the user opens them.
 */
@Composable
fun rememberFileState(fileId: Int?, autoDownload: Boolean = true): FileState? {
    val access = LocalFileAccess.current ?: return null
    if (fileId == null) return null
    LaunchedEffect(fileId, autoDownload) {
        if (autoDownload && access.peek(fileId)?.path == null) {
            try { access.download(fileId) } catch (_: Exception) { }
        }
    }
    val flow = remember(fileId) { access.observe(fileId) }
    return flow.collectAsState(initial = access.peek(fileId)).value
}

/** A round profile picture: the photo once it has loaded, otherwise a coloured circle with [name]'s initials. */
@Composable
fun Avatar(fileId: Int?, name: String, size: Dp, modifier: Modifier = Modifier, isSavedMessages: Boolean = false) {
    if (isSavedMessages) {
        SavedMessagesAvatar(size, modifier)
        return
    }
    val file = rememberFileState(fileId)
    val path = file?.path
    if (path != null) {
        AsyncImage(path, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.size(size).clip(CircleShape))
    } else {
        AvatarPlaceholder(name, size, modifier)
    }
}

@Composable
fun PhotoContent(
    fileId: Int,
    width: Int,
    height: Int,
    modifier: Modifier = Modifier,
    thumbnailFileId: Int? = null,
    miniThumbnail: ByteArray? = null,
) {
    val file = rememberFileState(fileId)
    val thumb = rememberFileState(thumbnailFileId)
    val ratio = if (width > 0 && height > 0) (width.toFloat() / height).coerceIn(0.5f, 2f) else 1.33f
    Box(
        modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val path = file?.path
        val thumbPath = thumb?.path
        when {
            path != null -> {
                AsyncImage(
                    model = path,
                    contentDescription = "Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            thumbPath != null -> {
                AsyncImage(
                    model = thumbPath,
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(4.dp),
                )
            }
            miniThumbnail != null -> {
                AsyncImage(
                    model = miniThumbnail,
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(10.dp),
                )
            }
            else -> {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxSize()) {}
            }
        }
        if (path == null) {
            if (file?.failed == true && thumbPath == null && miniThumbnail == null) {
                Text("Couldn't load photo")
            } else {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val prog = file?.progress ?: 0f
                        AppLoader(
                            size = 26.dp,
                            color = Color.White,
                            strokeWidth = 2.2.dp,
                            progress = if (file?.downloading == true && prog > 0f) ({ prog }) else null,
                        )
                    }
                }
            }
        }
    }
}
