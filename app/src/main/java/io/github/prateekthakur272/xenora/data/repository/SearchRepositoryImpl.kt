package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.mapper.TdMapper
import io.github.prateekthakur272.xenora.data.telegram.TdException
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.MessageHit
import io.github.prateekthakur272.xenora.domain.model.SAVED_MESSAGES_TITLE
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.repository.SearchRepository
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepositoryImpl @Inject constructor(
    private val client: TelegramClient,
    private val mapper: TdMapper,
) : SearchRepository {
    private val store get() = client.store

    private suspend fun chat(id: Long): TdApi.Chat? =
        store.chat(id) ?: try { client.request(TdApi.GetChat(id)) } catch (_: TdException) { null }

    private suspend fun user(id: Long): TdApi.User? =
        store.user(id) ?: try { client.request(TdApi.GetUser(id)) } catch (_: TdException) { null }

    private fun selfId(): Long? = (store.option("my_id") as? TdApi.OptionValueInteger)?.value

    override suspend fun searchChats(query: String): List<Chat> =
        client.request(TdApi.SearchChats(query, null, RESULT_LIMIT)).chatIds.toList()
            .mapNotNull { chat(it) }.map { mapper.chat(it) }

    override suspend fun searchContacts(query: String): List<UserProfile> =
        client.request(TdApi.SearchContacts(query, RESULT_LIMIT)).userIds.toList()
            .mapNotNull { user(it) }.map { mapper.profile(it, null, selfId()) }

    override suspend fun searchMessages(query: String): List<MessageHit> =
        client.request(TdApi.SearchMessages(null, query, "", MESSAGE_LIMIT, null, null, 0, 0)).messages.toList().map { m ->
            val chat = chat(m.chatId)
            val saved = chat != null && mapper.isSavedMessages(chat)
            val mapped = mapper.message(m)
            MessageHit(
                chatId = m.chatId,
                messageId = m.id,
                chatTitle = if (saved) SAVED_MESSAGES_TITLE else chat?.title.orEmpty(),
                chatAvatarFileId = if (saved) null else chat?.photo?.small?.id,
                isSavedMessages = saved,
                // Your own messages say "You"; in groups the author's name tells you who said it.
                senderName = if (m.isOutgoing) "You" else mapped.senderName,
                text = mapper.preview(m.content),
                date = m.date,
            )
        }

    private companion object {
        const val RESULT_LIMIT = 20
        const val MESSAGE_LIMIT = 30
    }
}
