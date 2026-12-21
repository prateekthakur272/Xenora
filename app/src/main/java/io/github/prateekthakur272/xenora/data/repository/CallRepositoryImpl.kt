package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.mapper.TdMapper
import io.github.prateekthakur272.xenora.data.telegram.TdException
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.CallPage
import io.github.prateekthakur272.xenora.domain.model.CallRecord
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.repository.CallRepository
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallRepositoryImpl @Inject constructor(
    private val client: TelegramClient,
    private val mapper: TdMapper,
) : CallRepository {
    private val store get() = client.store

    private suspend fun chat(id: Long): TdApi.Chat? =
        store.chat(id) ?: try { client.request(TdApi.GetChat(id)) } catch (_: TdException) { null }

    override suspend fun history(offset: String, limit: Int, onlyMissed: Boolean): CallPage {
        val found = client.request(TdApi.SearchCallMessages(offset, limit, onlyMissed))
        val calls = found.messages.toList().mapNotNull { m ->
            val call = mapper.message(m).content as? MessageContent.Call ?: return@mapNotNull null
            val chat = chat(m.chatId)
            CallRecord(
                messageId = m.id,
                chatId = m.chatId,
                name = chat?.title.orEmpty(),
                avatarFileId = chat?.photo?.small?.id,
                isOutgoing = m.isOutgoing,
                call = call,
                date = m.date,
            )
        }
        return CallPage(calls, found.nextOffset.orEmpty())
    }
}
