package io.github.prateekthakur272.xenora.presentation.common

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class PickedImage(val path: String, val width: Int, val height: Int)

/** Copies a picker [uri] into app storage (TDLib needs a real file path) and reads its size. */
suspend fun importImage(context: Context, uri: Uri): PickedImage? = withContext(Dispatchers.IO) {
    try {
        val dir = File(context.cacheDir, "outgoing").apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } } ?: return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        PickedImage(file.path, bounds.outWidth.coerceAtLeast(0), bounds.outHeight.coerceAtLeast(0))
    } catch (e: Exception) {
        null
    }
}
