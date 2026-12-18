package io.github.prateekthakur272.xenora.domain

import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatFilter
import io.github.prateekthakur272.xenora.domain.model.ChatFolder
import io.github.prateekthakur272.xenora.domain.model.SecretChatDetails
import io.github.prateekthakur272.xenora.domain.model.SecretChatStage
import io.github.prateekthakur272.xenora.domain.model.formatAutoDeleteDuration
import io.github.prateekthakur272.xenora.domain.repository.ChatRepository
import io.github.prateekthakur272.xenora.domain.usecase.CloseSecretChat
import io.github.prateekthakur272.xenora.domain.usecase.ManageChat
import io.github.prateekthakur272.xenora.domain.usecase.OpenSecretChat
import io.github.prateekthakur272.xenora.domain.usecase.SetChatAutoDeleteTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretChatTest {
    private class FakeChats : ChatRepository {
        val calls = mutableListOf<String>()
        override fun observeChats(filter: ChatFilter): Flow<List<Chat>> = emptyFlow()
        override fun observeFolders(): Flow<List<ChatFolder>> = emptyFlow()
        override suspend fun loadMoreChats(filter: ChatFilter): Boolean = false
        override fun observeChat(chatId: Long): Flow<Chat?> = emptyFlow()
        override suspend fun open(chatId: Long) {}
        override suspend fun close(chatId: Long) {}
        override suspend fun createPrivateChat(userId: Long): Long = userId
        override suspend fun createSecretChat(userId: Long): Long {
            calls += "createSecret:$userId"
            return -999L
        }
        override suspend fun closeSecretChat(secretChatId: Int) { calls += "closeSecret:$secretChatId" }
        override suspend fun setMessageAutoDeleteTime(chatId: Long, seconds: Int) { calls += "ttl:$chatId:$seconds" }
        override suspend fun setMuted(chatId: Long, muted: Boolean) {}
        override suspend fun setPinned(chatId: Long, pinned: Boolean, inArchive: Boolean) {}
        override suspend fun setArchived(chatId: Long, archived: Boolean) {}
        override suspend fun markRead(chatId: Long) {}
        override suspend fun markUnread(chatId: Long) {}
        override suspend fun clearHistory(chatId: Long, revoke: Boolean) { calls += "clear:$chatId:$revoke" }
        override suspend fun deleteChat(chatId: Long, leave: Boolean, revoke: Boolean) { calls += "delete:$chatId:$leave:$revoke" }
    }

    @Test fun secretChatKeyGridAndHexFormatting() {
        val bytes = ByteArray(36) { it.toByte() }
        val details = SecretChatDetails(secretChatId = 7, peerUserId = 42L, stage = SecretChatStage.Ready, isOutbound = true, keyHash = bytes)

        val grid = details.keyColorIndices()
        assertEquals(144, grid.size)
        assertTrue(grid.all { it in 0..3 })
        // Byte 1 = 0x01 -> little-endian 2-bit pairs: (1, 0, 0, 0)
        assertEquals(listOf(0, 0, 0, 0, 1, 0, 0, 0), grid.take(8))

        val hexLines = details.keyHexFingerprint().lines()
        assertEquals(4, hexLines.size)
        assertEquals("00 01 02 03 04 05 06 07", hexLines.first())
    }

    @Test fun formatAutoDeleteDurationLabels() {
        assertEquals("Off", formatAutoDeleteDuration(0))
        assertEquals("15s", formatAutoDeleteDuration(15))
        assertEquals("5m", formatAutoDeleteDuration(300))
        assertEquals("1h", formatAutoDeleteDuration(3600))
        assertEquals("1d", formatAutoDeleteDuration(86_400))
        assertEquals("1w", formatAutoDeleteDuration(604_800))
    }

    @Test fun secretChatUseCasesDelegateToRepository() = runBlocking {
        val repo = FakeChats()
        val chatId = OpenSecretChat(repo)(42L)
        SetChatAutoDeleteTime(repo)(chatId, 30)
        CloseSecretChat(repo)(7)

        assertEquals(-999L, chatId)
        assertEquals(listOf("createSecret:42", "ttl:-999:30", "closeSecret:7"), repo.calls)
    }

    @Test fun keyVerificationDetectsMatchAndRekeying() {
        val original = SecretChatDetails(secretChatId = 7, peerUserId = 42L, stage = SecretChatStage.Ready, isOutbound = true, keyHash = ByteArray(36) { 1 })
        val verifiedMap = mapOf(7 to original.keyHexFingerprint())

        assertTrue(original.isVerifiedAgainst(verifiedMap))
        assertEquals(false, original.hasKeyChanged(verifiedMap))

        val rotated = original.copy(keyHash = ByteArray(36) { 2 })
        assertEquals(false, rotated.isVerifiedAgainst(verifiedMap))
        assertTrue(rotated.hasKeyChanged(verifiedMap))
    }

    @Test fun manageChatClearAndDeleteForwardRevokeFlags() = runBlocking {
        val repo = FakeChats()
        val manage = ManageChat(repo)
        manage.clearHistory(chatId = 10L, revoke = true)
        manage.delete(chatId = 10L, leave = false, revoke = true)
        manage.delete(chatId = 20L, leave = true, revoke = false)

        assertEquals(
            listOf("clear:10:true", "delete:10:false:true", "delete:20:true:false"),
            repo.calls,
        )
    }
}
