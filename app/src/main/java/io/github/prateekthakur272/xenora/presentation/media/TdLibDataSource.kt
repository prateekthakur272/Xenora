package io.github.prateekthakur272.xenora.presentation.media

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

internal fun tdStreamUri(fileId: Int): Uri = Uri.parse("tdfile://$fileId")

/**
 * Media3 [DataSource] that streams byte ranges directly from TDLib without requiring the full
 * video file to be downloaded upfront.
 */
@OptIn(UnstableApi::class)
internal class TdLibDataSource(
    private val fileAccess: FileAccess,
) : BaseDataSource(/* isNetwork = */ true) {

    class Factory(private val fileAccess: FileAccess) : DataSource.Factory {
        override fun createDataSource(): DataSource = TdLibDataSource(fileAccess)
    }

    private var currentUri: Uri? = null
    private var fileId: Int = -1
    private var position: Long = 0L
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var opened: Boolean = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        val uri = dataSpec.uri
        val id = uri.host?.toIntOrNull()
            ?: uri.pathSegments.firstOrNull()?.toIntOrNull()
            ?: throw IOException("Invalid TDLib stream uri: $uri")
        currentUri = uri
        fileId = id
        position = dataSpec.position

        val stream = fileAccess.stream ?: throw IOException("Streaming is not configured")
        val totalSize = try {
            runBlocking(Dispatchers.IO) { stream.size(id) }
        } catch (e: CancellationException) {
            throw InterruptedIOException("Stream open cancelled").apply { initCause(e) }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw InterruptedIOException("Stream open interrupted").apply { initCause(e) }
        } catch (e: Exception) {
            throw IOException("Failed to resolve stream size", e)
        }

        if (totalSize > 0L && position > totalSize) {
            throw IOException("Stream offset $position past EOF $totalSize")
        }

        bytesRemaining = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            totalSize > 0L -> (totalSize - position).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }

        opened = true
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val stream = fileAccess.stream ?: throw IOException("Streaming is not configured")
        val maxRead = if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            minOf(length.toLong(), bytesRemaining).toInt()
        } else {
            length
        }

        val readCount = try {
            runBlocking(Dispatchers.IO) {
                stream.read(fileId, position, buffer, offset, maxRead)
            }
        } catch (e: CancellationException) {
            throw InterruptedIOException("Stream read cancelled").apply { initCause(e) }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw InterruptedIOException("Stream read interrupted").apply { initCause(e) }
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException("Failed reading TDLib stream", e)
        }

        if (readCount < 0) return C.RESULT_END_OF_INPUT
        position += readCount
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= readCount
        }
        bytesTransferred(readCount)
        return readCount
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        currentUri = null
        fileId = -1
        position = 0L
        bytesRemaining = C.LENGTH_UNSET.toLong()
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}
