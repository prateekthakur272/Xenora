package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.mapper.TdMapper
import io.github.prateekthakur272.xenora.data.telegram.StoreChange
import io.github.prateekthakur272.xenora.data.telegram.TdException
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.ProfileEdit
import io.github.prateekthakur272.xenora.domain.model.ReportOption
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.model.UsernameAvailability
import io.github.prateekthakur272.xenora.domain.repository.ProfileRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val client: TelegramClient,
    private val mapper: TdMapper,
) : ProfileRepository {
    private val store get() = client.store

    private fun selfId(): Long? = (store.option("my_id") as? TdApi.OptionValueInteger)?.value

    private fun current(userId: Long): UserProfile? =
        store.user(userId)?.let { mapper.profile(it, store.userFullInfo(userId), selfId()) }

    override fun observeUser(userId: Long): Flow<UserProfile?> = channelFlow {
        send(current(userId))
        // Ask Telegram for what it has not sent yet (the user itself, and the bio); the answers arrive as store updates.
        launch { try { client.request(TdApi.GetUser(userId)) } catch (_: TdException) { } }
        launch { try { client.request(TdApi.GetUserFullInfo(userId)) } catch (_: TdException) { } }
        launch { store.changes.filter { it is StoreChange.User && it.id == userId }.collect { send(current(userId)) } }
        awaitClose()
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeMe(): Flow<UserProfile?> =
        store.options.map { selfId() }.distinctUntilChanged().flatMapLatest { id -> if (id == null) kotlinx.coroutines.flow.flowOf(null) else observeUser(id) }

    override suspend fun updateName(firstName: String, lastName: String) = send { client.request(TdApi.SetName(firstName, lastName)) }
    override suspend fun updateBio(bio: String) = send { client.request(TdApi.SetBio(bio)) }
    override suspend fun updateUsername(username: String) = send { client.request(TdApi.SetUsername(username)) }

    override fun observeContacts(): Flow<List<UserProfile>> = channelFlow {
        var ids: List<Long> = emptyList()
        suspend fun emitContacts() = send(ids.mapNotNull { current(it) }.sortedBy { it.fullName.lowercase() })
        launch {
            ids = try { client.request(TdApi.GetContacts()).userIds.toList() } catch (_: TdException) { emptyList() }
            // GetContacts only returns ids; the users themselves arrive as store updates, so wait for them.
            emitContacts()
        }
        launch {
            store.changes.filter { it is StoreChange.User }.collect { emitContacts() }
        }
        awaitClose()
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun setProfilePhoto(path: String) =
        send { client.request(TdApi.SetProfilePhoto(TdApi.InputChatPhotoStatic(TdApi.InputFileLocal(path)), false)) }

    override suspend fun removeProfilePhoto() {
        val id = selfId() ?: throw AppException("Account is not ready yet.")
        val photoId = store.user(id)?.profilePhoto?.id
            ?: try { client.request(TdApi.GetUser(id)).profilePhoto?.id } catch (_: TdException) { null }
            ?: return
        if (photoId == 0L) return
        send { client.request(TdApi.DeleteProfilePhoto(photoId)) }
    }

    override suspend fun checkUsername(username: String): UsernameAvailability {
        val clean = username.trim().removePrefix("@")
        if (clean.isEmpty()) return UsernameAvailability.Idle
        ProfileEdit.validateUsername(clean)?.let { return UsernameAvailability.Unavailable(it) }
        val currentUsername = selfId()?.let { current(it)?.username }
        if (clean.equals(currentUsername, ignoreCase = true)) return UsernameAvailability.Current
        return try {
            val chatId = selfId()?.takeIf { store.chat(it) != null } ?: 0L
            when (client.request(TdApi.CheckChatUsername(chatId, clean))) {
                is TdApi.CheckChatUsernameResultOk -> UsernameAvailability.Available
                is TdApi.CheckChatUsernameResultUsernameOccupied ->
                    UsernameAvailability.Unavailable("That username is already taken.")
                is TdApi.CheckChatUsernameResultUsernameInvalid ->
                    UsernameAvailability.Unavailable("That username isn't valid.")
                is TdApi.CheckChatUsernameResultUsernamePurchasable ->
                    UsernameAvailability.Unavailable("That username is reserved on Fragment.")
                else -> UsernameAvailability.Unavailable("That username isn't available.")
            }
        } catch (e: TdException) {
            UsernameAvailability.Unavailable(friendly(e))
        }
    }

    override fun observeBlocked(userId: Long): Flow<Boolean> = channelFlow {
        fun blocked() = store.userFullInfo(userId)?.blockList != null
        send(blocked())
        launch { store.changes.filter { it is StoreChange.User && it.id == userId }.collect { send(blocked()) } }
        awaitClose()
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun setBlocked(userId: Long, blocked: Boolean) = send {
        client.request(TdApi.SetMessageSenderBlockList(TdApi.MessageSenderUser(userId), if (blocked) TdApi.BlockListMain() else null))
    }

    override suspend fun removeContact(userId: Long) = send { client.request(TdApi.RemoveContacts(longArrayOf(userId))) }

    override suspend fun reportUser(userId: Long, optionId: ByteArray, text: String): ReportStep {
        val chatId = try {
            client.request(TdApi.CreatePrivateChat(userId, false)).id
        } catch (e: TdException) { throw AppException(friendly(e)) }
        val result = try {
            client.request(TdApi.ReportChat(chatId, optionId, LongArray(0), text))
        } catch (e: TdException) { throw AppException(friendly(e)) }
        return when (result) {
            is TdApi.ReportChatResultOk -> ReportStep.Done
            is TdApi.ReportChatResultOptionRequired ->
                ReportStep.Choose(result.title, result.options.map { ReportOption(it.id, it.text) })
            is TdApi.ReportChatResultTextRequired -> ReportStep.Describe(result.optionId, result.isOptional)
            is TdApi.ReportChatResultMessagesRequired -> ReportStep.NeedsMessages
            else -> ReportStep.Done
        }
    }

    /** Runs a TDLib edit and turns Telegram's error codes into sentences a person can act on. */
    private suspend fun send(block: suspend () -> Any) {
        try { block() } catch (e: TdException) { throw AppException(friendly(e)) }
    }

    private fun friendly(e: TdException): String = when {
        "USERNAME_OCCUPIED" in e.message.orEmpty() -> "That username is already taken."
        "USERNAME_INVALID" in e.message.orEmpty() -> "That username isn't valid."
        "USERNAME_PURCHASE_AVAILABLE" in e.message.orEmpty() -> "That username is reserved."
        "USERNAME_NOT_MODIFIED" in e.message.orEmpty() -> "That is already your username."
        "FIRSTNAME_INVALID" in e.message.orEmpty() -> "That first name isn't allowed."
        "FLOOD_WAIT" in e.message.orEmpty() -> "Too many changes in a short time. Try again in a few minutes."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "Couldn't save your profile"
    }
}
