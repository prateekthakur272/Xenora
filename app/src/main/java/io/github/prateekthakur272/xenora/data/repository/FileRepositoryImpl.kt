package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.telegram.StoreChange
import io.github.prateekthakur272.xenora.data.telegram.TdException
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.FileState
import io.github.prateekthakur272.xenora.domain.repository.FileRepository
import java.io.IOException
import java.io.RandomAccessFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FileRepositoryImpl @Inject constructor(private val client: TelegramClient) : FileRepository {

    companion object {
        private const val STREAM_CHUNK_BYTES = 512L * 1024L
        private const val STREAM_LOOKAHEAD_TOLERANCE = 256L * 1024L
        private const val STREAM_WAIT_TIMEOUT_MS = 25_000L
    }

    override fun observe(fileId: Int): Flow<FileState> = channelFlow {
        // Subscribe first so a change between "read current" and "listen" is not missed.
        val job = launch {
            client.store.changes.filter { it is StoreChange.File && it.id == fileId }.collect {
                client.store.file(fileId)?.let { f -> send(f.toState()) }
            }
        }
        val current = client.store.file(fileId)
            ?: try { client.request(TdApi.GetFile(fileId)) } catch (e: TdException) { send(FileState(fileId, failed = true)); null }
        current?.let { send(it.toState()) }
        job.join()
    }.distinctUntilChanged()

    override suspend fun ensureDownloaded(fileId: Int) {
        val f = client.store.file(fileId) ?: client.request(TdApi.GetFile(fileId))
        if (f.local.isDownloadingCompleted || f.local.isDownloadingActive || !f.local.canBeDownloaded) return
        client.request(TdApi.DownloadFile(fileId, 16, 0, 0, false))
    }

    override suspend fun pauseDownload(fileId: Int) {
        client.request(TdApi.CancelDownloadFile(fileId, false))
    }

    override suspend fun fileSize(fileId: Int): Long {
        val f = client.store.file(fileId) ?: client.request(TdApi.GetFile(fileId))
        return f.size.takeIf { it > 0L } ?: f.expectedSize.takeIf { it > 0L } ?: -1L
    }

    override suspend fun readStreamBytes(
        fileId: Int,
        offset: Long,
        buffer: ByteArray,
        bufferOffset: Int,
        length: Int,
    ): Int {
        if (length <= 0) return 0
        var file = client.store.file(fileId) ?: client.request(TdApi.GetFile(fileId))
        val total = if (file.size > 0L) file.size else file.expectedSize
        if (total > 0L && offset >= total) return -1
        val targetCount = if (total > 0L) minOf(length.toLong(), total - offset).toInt() else length
        if (targetCount <= 0) return -1

        var availablePrefix = if (file.local.isDownloadingCompleted && file.local.path.isNotEmpty()) {
            targetCount.toLong()
        } else {
            client.request(TdApi.GetFileDownloadedPrefixSize(fileId, offset)).size
        }

        if (availablePrefix <= 0L) {
            val activeEnd = file.local.downloadOffset + file.local.downloadedPrefixSize
            val coveredByOngoing = file.local.isDownloadingActive &&
                file.local.downloadOffset <= offset &&
                (offset - activeEnd) in 0L..STREAM_LOOKAHEAD_TOLERANCE

            if (!coveredByOngoing) {
                if (!file.local.canBeDownloaded) {
                    throw IOException("Media file cannot be downloaded")
                }
                val chunkLimit = if (total > 0L) minOf(STREAM_CHUNK_BYTES, total - offset) else STREAM_CHUNK_BYTES
                client.request(TdApi.DownloadFile(fileId, 32, offset, chunkLimit, false))
            }

            var restarts = 0
            withTimeout(STREAM_WAIT_TIMEOUT_MS) {
                while (availablePrefix <= 0L) {
                    currentCoroutineContext().ensureActive()
                    val latest = client.store.file(fileId) ?: client.request(TdApi.GetFile(fileId))
                    file = latest
                    if (latest.local.isDownloadingCompleted && latest.local.path.isNotEmpty()) {
                        availablePrefix = targetCount.toLong()
                        break
                    }
                    availablePrefix = client.request(TdApi.GetFileDownloadedPrefixSize(fileId, offset)).size
                    if (availablePrefix > 0L) break
                    if (!latest.local.isDownloadingActive) {
                        if (!latest.local.canBeDownloaded || restarts >= 2) {
                            throw IOException("Media download stopped before requested offset")
                        }
                        restarts++
                        val chunkLimit = if (total > 0L) minOf(STREAM_CHUNK_BYTES, total - offset) else STREAM_CHUNK_BYTES
                        client.request(TdApi.DownloadFile(fileId, 32, offset, chunkLimit, false))
                    }
                    withTimeoutOrNull(150L) {
                        client.store.changes.first { it is StoreChange.File && it.id == fileId }
                    }
                }
            }
        }

        val fresh = client.store.file(fileId) ?: client.request(TdApi.GetFile(fileId))
        val toReadNow = minOf(targetCount.toLong(), availablePrefix).toInt().coerceAtLeast(1)
        val localPath = fresh.local.path
        if (localPath.isNotEmpty()) {
            val diskBytes = withContext(Dispatchers.IO) {
                runCatching {
                    RandomAccessFile(localPath, "r").use { raf ->
                        if (raf.length() <= offset) return@use -1
                        raf.seek(offset)
                        raf.read(buffer, bufferOffset, toReadNow)
                    }
                }.getOrDefault(-1)
            }
            if (diskBytes > 0) return diskBytes
        }

        val data = client.request(TdApi.ReadFilePart(fileId, offset, toReadNow.toLong())).data
        if (data.isEmpty()) return -1
        val copied = minOf(data.size, targetCount)
        System.arraycopy(data, 0, buffer, bufferOffset, copied)
        return copied
    }

    private fun TdApi.File.toState(): FileState {
        val total = if (size > 0) size else expectedSize
        val downloaded = maxOf(local.downloadedPrefixSize, local.downloadedSize)
        return FileState(
            id = id,
            path = local.path.takeIf { local.isDownloadingCompleted && it.isNotEmpty() },
            downloading = local.isDownloadingActive,
            progress = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f,
            downloadedBytes = downloaded,
        )
    }
}
