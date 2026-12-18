package io.github.prateekthakur272.xenora.presentation.media

import io.github.prateekthakur272.xenora.domain.model.FileState
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.repository.FileRepository
import io.github.prateekthakur272.xenora.domain.usecase.DownloadFile
import io.github.prateekthakur272.xenora.domain.usecase.ObserveFile
import io.github.prateekthakur272.xenora.domain.usecase.PauseFileDownload
import io.github.prateekthakur272.xenora.domain.usecase.StreamFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileAccessTest {
    private class FakeFiles(
        val states: List<FileState>,
        val payload: ByteArray = ByteArray(0),
    ) : FileRepository {
        val paused = mutableListOf<Int>()
        override fun observe(fileId: Int): Flow<FileState> = flowOf(*states.toTypedArray())
        override suspend fun ensureDownloaded(fileId: Int) = Unit
        override suspend fun pauseDownload(fileId: Int) { paused += fileId }
        override suspend fun fileSize(fileId: Int): Long = payload.size.toLong()
        override suspend fun readStreamBytes(
            fileId: Int,
            offset: Long,
            buffer: ByteArray,
            bufferOffset: Int,
            length: Int,
        ): Int {
            if (offset >= payload.size) return -1
            val count = minOf(length, payload.size - offset.toInt())
            System.arraycopy(payload, offset.toInt(), buffer, bufferOffset, count)
            return count
        }
    }

    private fun access(vararg states: FileState): FileAccess {
        val repo = FakeFiles(states.toList())
        return FileAccess(ObserveFile(repo), DownloadFile(repo), PauseFileDownload(repo), StreamFile(repo))
    }

    @Test fun nothingIsKnownUntilAFileHasBeenObserved() = assertNull(access(FileState(1, path = "/a")).peek(1))

    @Test fun peekReturnsTheLatestStateSeen() = runBlocking {
        val files = access(FileState(1, downloading = true, progress = 0.4f), FileState(1, path = "/tmp/1.jpg"))
        files.observe(1).toList()
        assertEquals("/tmp/1.jpg", files.peek(1)?.path)
    }

    @Test fun eachFileIsRememberedSeparately() = runBlocking {
        val files = access(FileState(1, path = "/tmp/1.jpg"))
        files.observe(1).toList()
        assertNull(files.peek(2))
    }

    @Test fun pauseDownloadDelegatesToRepository() = runBlocking {
        val repo = FakeFiles(emptyList())
        val pause = PauseFileDownload(repo)
        pause(42)
        assertEquals(listOf(42), repo.paused)
    }

    @Test fun streamReadsRequestedByteSliceWithoutFullDownload() = runBlocking {
        val bytes = "0123456789ABCDEF".encodeToByteArray()
        val repo = FakeFiles(emptyList(), bytes)
        val stream = StreamFile(repo)
        assertEquals(16L, stream.size(7))
        val out = ByteArray(4)
        val n = stream.read(7, 6L, out, 0, 4)
        assertEquals(4, n)
        assertArrayEquals("6789".encodeToByteArray(), out)
        assertEquals(-1, stream.read(7, 16L, out, 0, 4))
    }

    @Test fun photoAndVideoContentCompareMiniThumbnailsByValue() {
        val a = MessageContent.Photo(1, 100, 100, "cap", thumbnailFileId = 2, miniThumbnail = byteArrayOf(1, 2, 3))
        val b = MessageContent.Photo(1, 100, 100, "cap", thumbnailFileId = 2, miniThumbnail = byteArrayOf(1, 2, 3))
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }
}
