package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.telegram.TdException
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.ActiveSession
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.BlockedSender
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleKind
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleSummary
import io.github.prateekthakur272.xenora.domain.model.PrivacySettingKey
import io.github.prateekthakur272.xenora.domain.model.SecuritySummary
import io.github.prateekthakur272.xenora.domain.repository.PrivacySecurityRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrivacySecurityRepositoryImpl @Inject constructor(
    private val client: TelegramClient,
) : PrivacySecurityRepository {
    private val rawRules = ConcurrentHashMap<PrivacySettingKey, Array<TdApi.UserPrivacySettingRule>>()

    override fun observePrivacyRules(): Flow<Map<PrivacySettingKey, PrivacyRuleSummary>> = channelFlow {
        val current = ConcurrentHashMap<PrivacySettingKey, PrivacyRuleSummary>()

        launch {
            PrivacySettingKey.entries.map { key ->
                async {
                    val rules = try {
                        client.request(TdApi.GetUserPrivacySettingRules(key.toTdSetting())).rules
                    } catch (_: TdException) {
                        null
                    }
                    if (rules != null) {
                        rawRules[key] = rules
                        current[key] = rules.toSummary()
                    }
                }
            }.awaitAll()
            send(current.toMap())
        }

        launch {
            client.updates.collect { update ->
                if (update is TdApi.UpdateUserPrivacySettingRules) {
                    val key = update.setting.toKey() ?: return@collect
                    rawRules[key] = update.rules.rules
                    current[key] = update.rules.rules.toSummary()
                    send(current.toMap())
                }
            }
        }
        awaitClose()
    }

    override suspend fun setPrivacyRule(key: PrivacySettingKey, audience: PrivacyRuleKind) {
        val existing = rawRules[key] ?: emptyArray()
        val updated = existing.withAudience(audience)
        try {
            client.request(TdApi.SetUserPrivacySettingRules(key.toTdSetting(), TdApi.UserPrivacySettingRules(updated)))
            rawRules[key] = updated
        } catch (e: TdException) {
            throw AppException(friendlyError(e))
        }
    }

    override suspend fun loadSecuritySummary(): SecuritySummary = coroutineScope {
        val passwordJob = async { runCatching { client.request(TdApi.GetPasswordState()) }.getOrNull() }
        val ttlJob = async { runCatching { client.request(TdApi.GetAccountTtl()) }.getOrNull() }
        val readDateJob = async { runCatching { client.request(TdApi.GetReadDatePrivacySettings()) }.getOrNull() }
        val sessionsJob = async { runCatching { client.request(TdApi.GetActiveSessions()) }.getOrNull() }
        val blockedJob = async {
            runCatching { client.request(TdApi.GetBlockedMessageSenders(TdApi.BlockListMain(), 0, 50)) }.getOrNull()
        }

        val password = passwordJob.await()
        val ttl = ttlJob.await()
        val readDate = readDateJob.await()
        val sessions = sessionsJob.await()?.sessions.orEmpty()
            .sortedWith(compareByDescending<TdApi.Session> { it.isCurrent }.thenByDescending { it.lastActiveDate })
            .map(TdApi.Session::toActiveSession)
        val blockedResult = blockedJob.await()
        val blockedSenders = blockedResult?.senders.orEmpty().map { sender ->
            async { resolveBlockedSender(sender) }
        }.awaitAll()

        SecuritySummary(
            hasPassword = password?.hasPassword == true,
            passwordHint = password?.passwordHint?.takeIf { it.isNotBlank() },
            recoveryEmail = password?.loginEmailAddressPattern?.takeIf { it.isNotBlank() },
            accountTtlDays = ttl?.days ?: 180,
            showReadDate = readDate?.showReadDate ?: true,
            sessions = sessions,
            blockedCount = blockedResult?.totalCount ?: blockedSenders.size,
            blockedSenders = blockedSenders,
        )
    }

    override suspend fun setShowReadDate(show: Boolean) = send {
        client.request(TdApi.SetReadDatePrivacySettings(TdApi.ReadDatePrivacySettings(show)))
    }

    override suspend fun setAccountTtlDays(days: Int) = send {
        client.request(TdApi.SetAccountTtl(TdApi.AccountTtl(days)))
    }

    override suspend fun terminateSession(sessionId: Long) = send {
        client.request(TdApi.TerminateSession(sessionId))
    }

    override suspend fun terminateAllOtherSessions() = send {
        client.request(TdApi.TerminateAllOtherSessions())
    }

    override suspend fun unblockSender(sender: BlockedSender) = send {
        val tdSender = if (sender.isUser) TdApi.MessageSenderUser(sender.senderId) else TdApi.MessageSenderChat(sender.senderId)
        client.request(TdApi.SetMessageSenderBlockList(tdSender, null))
    }

    private suspend fun resolveBlockedSender(sender: TdApi.MessageSender): BlockedSender = when (sender) {
        is TdApi.MessageSenderUser -> {
            val user = client.store.user(sender.userId)
                ?: runCatching { client.request(TdApi.GetUser(sender.userId)) }.getOrNull()
            val fullName = listOfNotNull(user?.firstName, user?.lastName).filter { it.isNotBlank() }.joinToString(" ")
            val username = user?.usernames?.activeUsernames?.firstOrNull()?.takeIf { it.isNotBlank() }
            BlockedSender(
                senderId = sender.userId,
                isUser = true,
                title = fullName.ifBlank { "User ${sender.userId}" },
                username = username,
            )
        }
        is TdApi.MessageSenderChat -> {
            val chat = client.store.chat(sender.chatId)
                ?: runCatching { client.request(TdApi.GetChat(sender.chatId)) }.getOrNull()
            BlockedSender(
                senderId = sender.chatId,
                isUser = false,
                title = chat?.title?.ifBlank { null } ?: "Chat ${sender.chatId}",
                username = null,
            )
        }
        else -> BlockedSender(0L, true, "Unknown", null)
    }

    private suspend fun send(block: suspend () -> Any) {
        try {
            block()
        } catch (e: TdException) {
            throw AppException(friendlyError(e))
        }
    }

    private fun friendlyError(e: TdException): String = when {
        "PREMIUM_ACCOUNT_REQUIRED" in e.message.orEmpty() -> "Changing this privacy option requires Telegram Premium."
        "FRESH_CHANGE_ADMINS_FORBIDDEN" in e.message.orEmpty() || "FRESH_RESET_AUTHORIZATION_FORBIDDEN" in e.message.orEmpty() ->
            "For security, wait 24 hours after logging in on this device."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "Couldn't update privacy setting"
    }
}

internal fun PrivacySettingKey.toTdSetting(): TdApi.UserPrivacySetting = when (this) {
    PrivacySettingKey.PhoneNumber -> TdApi.UserPrivacySettingShowPhoneNumber()
    PrivacySettingKey.LastSeen -> TdApi.UserPrivacySettingShowStatus()
    PrivacySettingKey.ProfilePhotos -> TdApi.UserPrivacySettingShowProfilePhoto()
    PrivacySettingKey.Bio -> TdApi.UserPrivacySettingShowBio()
    PrivacySettingKey.ForwardedMessages -> TdApi.UserPrivacySettingShowLinkInForwardedMessages()
    PrivacySettingKey.Calls -> TdApi.UserPrivacySettingAllowCalls()
    PrivacySettingKey.PeerToPeerCalls -> TdApi.UserPrivacySettingAllowPeerToPeerCalls()
    PrivacySettingKey.ChatInvites -> TdApi.UserPrivacySettingAllowChatInvites()
    PrivacySettingKey.VoiceMessages -> TdApi.UserPrivacySettingAllowPrivateVoiceAndVideoNoteMessages()
}

internal fun TdApi.UserPrivacySetting.toKey(): PrivacySettingKey? = when (this) {
    is TdApi.UserPrivacySettingShowPhoneNumber -> PrivacySettingKey.PhoneNumber
    is TdApi.UserPrivacySettingShowStatus -> PrivacySettingKey.LastSeen
    is TdApi.UserPrivacySettingShowProfilePhoto -> PrivacySettingKey.ProfilePhotos
    is TdApi.UserPrivacySettingShowBio -> PrivacySettingKey.Bio
    is TdApi.UserPrivacySettingShowLinkInForwardedMessages -> PrivacySettingKey.ForwardedMessages
    is TdApi.UserPrivacySettingAllowCalls -> PrivacySettingKey.Calls
    is TdApi.UserPrivacySettingAllowPeerToPeerCalls -> PrivacySettingKey.PeerToPeerCalls
    is TdApi.UserPrivacySettingAllowChatInvites -> PrivacySettingKey.ChatInvites
    is TdApi.UserPrivacySettingAllowPrivateVoiceAndVideoNoteMessages -> PrivacySettingKey.VoiceMessages
    else -> null
}

internal fun Array<TdApi.UserPrivacySettingRule>.toSummary(): PrivacyRuleSummary {
    var audience = PrivacyRuleKind.Nobody
    var allowExceptions = 0
    var restrictExceptions = 0
    for (rule in this) {
        when (rule) {
            is TdApi.UserPrivacySettingRuleAllowAll -> {
                audience = PrivacyRuleKind.Everyone
                break
            }
            is TdApi.UserPrivacySettingRuleAllowContacts -> {
                audience = PrivacyRuleKind.Contacts
                break
            }
            is TdApi.UserPrivacySettingRuleRestrictAll -> {
                audience = PrivacyRuleKind.Nobody
                break
            }
            is TdApi.UserPrivacySettingRuleAllowUsers -> allowExceptions += rule.userIds.size
            is TdApi.UserPrivacySettingRuleAllowChatMembers -> allowExceptions += rule.chatIds.size
            is TdApi.UserPrivacySettingRuleRestrictUsers -> restrictExceptions += rule.userIds.size
            is TdApi.UserPrivacySettingRuleRestrictChatMembers -> restrictExceptions += rule.chatIds.size
            else -> Unit
        }
    }
    return PrivacyRuleSummary(audience, allowExceptions, restrictExceptions)
}

internal fun Array<TdApi.UserPrivacySettingRule>.withAudience(audience: PrivacyRuleKind): Array<TdApi.UserPrivacySettingRule> {
    val exceptions = filter {
        it is TdApi.UserPrivacySettingRuleAllowUsers ||
            it is TdApi.UserPrivacySettingRuleAllowChatMembers ||
            it is TdApi.UserPrivacySettingRuleRestrictUsers ||
            it is TdApi.UserPrivacySettingRuleRestrictChatMembers
    }
    val tail: List<TdApi.UserPrivacySettingRule> = when (audience) {
        PrivacyRuleKind.Everyone -> listOf(TdApi.UserPrivacySettingRuleAllowAll())
        PrivacyRuleKind.Contacts -> listOf(TdApi.UserPrivacySettingRuleAllowContacts(), TdApi.UserPrivacySettingRuleRestrictAll())
        PrivacyRuleKind.Nobody -> listOf(TdApi.UserPrivacySettingRuleRestrictAll())
    }
    return (exceptions + tail).toTypedArray()
}

internal fun TdApi.Session.toActiveSession(): ActiveSession = ActiveSession(
    id = id,
    appName = applicationName.orEmpty(),
    appVersion = applicationVersion.orEmpty(),
    deviceModel = deviceModel.orEmpty(),
    platform = platform.orEmpty(),
    systemVersion = systemVersion.orEmpty(),
    location = location.orEmpty(),
    ip = ipAddress.orEmpty(),
    lastActiveDate = lastActiveDate,
    isCurrent = isCurrent,
    isOfficial = isOfficialApplication,
)
