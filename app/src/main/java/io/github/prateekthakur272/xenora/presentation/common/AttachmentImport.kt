package io.github.prateekthakur272.xenora.presentation.common

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.OpenableColumns
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.content.ContextCompat
import io.github.prateekthakur272.xenora.domain.model.OutgoingAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/** Pure helpers that turn what the system pickers return into an [OutgoingAttachment]; null means it could not be read. */

private fun displayName(context: Context, uri: Uri): String? =
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }

/** Copies [uri] to app storage under its original file name (TDLib needs a real path, and the name is shown to the receiver). */
private fun copyToOutgoing(context: Context, uri: Uri, fallbackName: String): File? {
    val name = File(displayName(context, uri) ?: fallbackName).name.ifBlank { fallbackName }
    val dir = File(context.cacheDir, "outgoing/${System.currentTimeMillis()}").apply { mkdirs() }
    val file = File(dir, name)
    val input = context.contentResolver.openInputStream(uri) ?: return null
    input.use { src -> file.outputStream().use { src.copyTo(it) } }
    return file
}

private inline fun <T> MediaMetadataRetriever.use(block: (MediaMetadataRetriever) -> T): T =
    try { block(this) } finally { release() }

private fun MediaMetadataRetriever.int(key: Int): Int = extractMetadata(key)?.toIntOrNull() ?: 0

suspend fun importFile(context: Context, uri: Uri): OutgoingAttachment.File? = withContext(Dispatchers.IO) {
    runCatching { copyToOutgoing(context, uri, "file")?.let { OutgoingAttachment.File(it.path) } }.getOrNull()
}

suspend fun importVideo(context: Context, uri: Uri): OutgoingAttachment.Video? = withContext(Dispatchers.IO) {
    runCatching {
        val file = copyToOutgoing(context, uri, "video.mp4") ?: return@runCatching null
        MediaMetadataRetriever().use { r ->
            r.setDataSource(file.path)
            var w = r.int(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            var h = r.int(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            // Phone videos are often stored sideways with a rotation flag; Telegram wants the displayed size.
            if (r.int(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 != 0) { val t = w; w = h; h = t }
            OutgoingAttachment.Video(file.path, w, h, r.int(MediaMetadataRetriever.METADATA_KEY_DURATION) / 1000)
        }
    }.getOrNull()
}

suspend fun importAudio(context: Context, uri: Uri): OutgoingAttachment.Audio? = withContext(Dispatchers.IO) {
    runCatching {
        val file = copyToOutgoing(context, uri, "audio.mp3") ?: return@runCatching null
        MediaMetadataRetriever().use { r ->
            r.setDataSource(file.path)
            OutgoingAttachment.Audio(
                path = file.path,
                durationSeconds = r.int(MediaMetadataRetriever.METADATA_KEY_DURATION) / 1000,
                title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty(),
                performer = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty(),
            )
        }
    }.getOrNull()
}

/**
 * Picks one phone number from the system contact list. The system grants read access to just the chosen row, so the
 * app needs no contacts permission.
 */
class PickPhoneContact : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit) =
        Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = intent?.data
}

suspend fun readContact(context: Context, uri: Uri): OutgoingAttachment.Contact? = withContext(Dispatchers.IO) {
    runCatching {
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER)
        context.contentResolver.query(uri, projection, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val name = c.getString(0).orEmpty().trim()
            val number = c.getString(1).orEmpty().trim()
            if (number.isEmpty()) return@use null
            OutgoingAttachment.Contact(
                firstName = name.substringBefore(' ').ifEmpty { number },
                lastName = name.substringAfter(' ', "").trim(),
                phoneNumber = number,
            )
        }
    }.getOrNull()
}

/** The device's current position, or null when location is off or no fix is available. Needs a location permission. */
@SuppressLint("MissingPermission")
suspend fun currentLocation(context: Context): OutgoingAttachment.Location? {
    val manager = ContextCompat.getSystemService(context, LocationManager::class.java) ?: return null
    val providers = manager.getProviders(true).filter { it != LocationManager.PASSIVE_PROVIDER }
    if (providers.isEmpty()) return null
    val fresh: Location? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        suspendCancellableCoroutine { cont ->
            val signal = android.os.CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            manager.getCurrentLocation(providers.first(), signal, ContextCompat.getMainExecutor(context)) { if (cont.isActive) cont.resume(it) }
        }
    } else null
    val fix = fresh ?: providers.mapNotNull { manager.getLastKnownLocation(it) }.maxByOrNull { it.time } ?: return null
    return OutgoingAttachment.Location(fix.latitude, fix.longitude)
}
