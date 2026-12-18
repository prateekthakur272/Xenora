package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.telegram.TdException
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.ChatScopeNotificationSettings
import io.github.prateekthakur272.xenora.domain.model.NotificationScope
import io.github.prateekthakur272.xenora.domain.model.NotificationSoundItem
import io.github.prateekthakur272.xenora.domain.repository.NotificationSettingsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

private const val SCOPE_MUTE_FOREVER = Int.MAX_VALUE

@Singleton
class NotificationSettingsRepositoryImpl @Inject constructor(
    private val client: TelegramClient,
) : NotificationSettingsRepository {
    private val fetchedScopes = MutableStateFlow<Map<String, TdApi.ScopeNotificationSettings>>(emptyMap())

    override fun observeScopeSettings(): Flow<Map<NotificationScope, ChatScopeNotificationSettings>> =
        combine(fetchedScopes, client.store.scopeNotificationSettings) { fetched, live ->
            NotificationScope.entries.associateWith { scope ->
                (live[scope.key] ?: fetched[scope.key])?.toScopeSettings(scope)
                    ?: ChatScopeNotificationSettings(scope)
            }
        }

    override suspend fun refreshScopes() = coroutineScope {
        val loaded = NotificationScope.entries.map { scope ->
            async {
                val settings = runCatching {
                    client.request(TdApi.GetScopeNotificationSettings(scope.toTdScope()))
                }.getOrNull()
                if (settings != null) scope.key to settings else null
            }
        }.awaitAll().filterNotNull().toMap()
        if (loaded.isNotEmpty()) {
            fetchedScopes.update { it + loaded }
        }
    }

    override suspend fun savedSounds(): List<NotificationSoundItem> = try {
        client.request(TdApi.GetSavedNotificationSounds()).notificationSounds
            .map { sound -> NotificationSoundItem(sound.id, sound.title.ifBlank { "Sound ${sound.id}" }) }
    } catch (_: TdException) {
        emptyList()
    }

    override suspend fun setScopeEnabled(scope: NotificationScope, enabled: Boolean) =
        updateScope(scope) { muteFor = if (enabled) 0 else SCOPE_MUTE_FOREVER }

    override suspend fun setShowPreview(scope: NotificationScope, showPreview: Boolean) =
        updateScope(scope) { this.showPreview = showPreview }

    override suspend fun setSound(scope: NotificationScope, soundId: Long) =
        updateScope(scope) { this.soundId = soundId }

    override suspend fun setDisablePinned(scope: NotificationScope, disablePinned: Boolean) =
        updateScope(scope) { this.disablePinnedMessageNotifications = disablePinned }

    override suspend fun setDisableMentions(scope: NotificationScope, disableMentions: Boolean) =
        updateScope(scope) { this.disableMentionNotifications = disableMentions }

    override suspend fun resetAllNotifications() {
        try {
            client.request(TdApi.ResetAllNotificationSettings())
            refreshScopes()
        } catch (e: TdException) {
            throw AppException(e.message?.takeIf { it.isNotBlank() } ?: "Couldn't reset notification settings")
        }
    }

    private suspend fun updateScope(
        scope: NotificationScope,
        mutate: TdApi.ScopeNotificationSettings.() -> Unit,
    ) {
        try {
            val current = client.store.scopeNotificationSettings.value[scope.key]
                ?: fetchedScopes.value[scope.key]
                ?: client.request(TdApi.GetScopeNotificationSettings(scope.toTdScope()))
            val next = current.copyWith(mutate)
            client.request(TdApi.SetScopeNotificationSettings(scope.toTdScope(), next))
            fetchedScopes.update { it + (scope.key to next) }
        } catch (e: TdException) {
            throw AppException(e.message?.takeIf { it.isNotBlank() } ?: "Couldn't update notifications")
        }
    }
}

internal fun NotificationScope.toTdScope(): TdApi.NotificationSettingsScope = when (this) {
    NotificationScope.PrivateChats -> TdApi.NotificationSettingsScopePrivateChats()
    NotificationScope.GroupChats -> TdApi.NotificationSettingsScopeGroupChats()
    NotificationScope.ChannelChats -> TdApi.NotificationSettingsScopeChannelChats()
}

internal fun TdApi.ScopeNotificationSettings.toScopeSettings(scope: NotificationScope): ChatScopeNotificationSettings =
    ChatScopeNotificationSettings(
        scope = scope,
        enabled = muteFor == 0,
        showPreview = showPreview,
        soundId = soundId,
        disablePinned = disablePinnedMessageNotifications,
        disableMentions = disableMentionNotifications,
    )

internal fun TdApi.ScopeNotificationSettings.copyWith(
    mutate: TdApi.ScopeNotificationSettings.() -> Unit,
): TdApi.ScopeNotificationSettings = TdApi.ScopeNotificationSettings(
    muteFor,
    soundId,
    showPreview,
    useDefaultMuteStories,
    muteStories,
    storySoundId,
    showStoryPoster,
    disablePinnedMessageNotifications,
    disableMentionNotifications,
).apply(mutate)
