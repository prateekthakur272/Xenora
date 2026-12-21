package io.github.prateekthakur272.xenora.data.mapper

import io.github.prateekthakur272.xenora.data.telegram.TelegramStore
import io.github.prateekthakur272.xenora.domain.model.SAVED_MESSAGES_TITLE
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedMessagesMapperTest {
    private fun privateChat(id: Long, userId: Long, title: String, photoFileId: Int): TdApi.Chat =
        TdApi.Chat().apply {
            this.id = id
            this.title = title
            type = TdApi.ChatTypePrivate(userId)
            positions = emptyArray()
            photo = TdApi.ChatPhotoInfo().apply {
                small = TdApi.File().apply { this.id = photoFileId }
            }
        }

    @Test
    fun ownPrivateChatMapsToSavedMessagesWithoutPhoto() {
        val store = TelegramStore()
        store.handle(TdApi.UpdateOption("my_id", TdApi.OptionValueInteger(42L)))
        val mapper = TdMapper(store)

        val mapped = mapper.chat(privateChat(id = 42L, userId = 42L, title = "Prateek Thakur", photoFileId = 99))

        assertTrue(mapped.isSavedMessages)
        assertEquals(SAVED_MESSAGES_TITLE, mapped.title)
        assertNull(mapped.avatarFileId)
    }

    @Test
    fun otherPrivateChatKeepsTitleAndPhoto() {
        val store = TelegramStore()
        store.handle(TdApi.UpdateOption("my_id", TdApi.OptionValueInteger(42L)))
        val mapper = TdMapper(store)

        val mapped = mapper.chat(privateChat(id = 7L, userId = 7L, title = "Aarav Sharma", photoFileId = 55))

        assertFalse(mapped.isSavedMessages)
        assertEquals("Aarav Sharma", mapped.title)
        assertEquals(55, mapped.avatarFileId)
    }

    @Test
    fun privateChatWithoutMyIdIsNotSavedMessages() {
        val store = TelegramStore()
        val mapper = TdMapper(store)

        val mapped = mapper.chat(privateChat(id = 42L, userId = 42L, title = "Prateek Thakur", photoFileId = 99))

        assertFalse(mapped.isSavedMessages)
        assertEquals("Prateek Thakur", mapped.title)
        assertEquals(99, mapped.avatarFileId)
    }
}
