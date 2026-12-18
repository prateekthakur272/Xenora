package io.github.prateekthakur272.xenora.presentation.features.settings

import io.github.prateekthakur272.xenora.data.repository.copyWith
import io.github.prateekthakur272.xenora.data.repository.toActiveSession
import io.github.prateekthakur272.xenora.data.repository.toKey
import io.github.prateekthakur272.xenora.data.repository.toScopeSettings
import io.github.prateekthakur272.xenora.data.repository.toSummary
import io.github.prateekthakur272.xenora.data.repository.toTdSetting
import io.github.prateekthakur272.xenora.data.repository.withAudience
import io.github.prateekthakur272.xenora.domain.model.ActiveSession
import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.AppSettings
import io.github.prateekthakur272.xenora.domain.model.BlockedSender
import io.github.prateekthakur272.xenora.domain.model.ChatScopeNotificationSettings
import io.github.prateekthakur272.xenora.domain.model.NotificationScope
import io.github.prateekthakur272.xenora.domain.model.NotificationSoundItem
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleKind
import io.github.prateekthakur272.xenora.domain.model.PrivacyRuleSummary
import io.github.prateekthakur272.xenora.domain.model.PrivacySettingKey
import io.github.prateekthakur272.xenora.domain.model.SecuritySummary
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.domain.repository.NotificationSettingsRepository
import io.github.prateekthakur272.xenora.domain.repository.PrivacySecurityRepository
import io.github.prateekthakur272.xenora.domain.repository.SettingsRepository
import io.github.prateekthakur272.xenora.domain.usecase.ManageAppSettings
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.formatAccountTtl
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.scopeSummary
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.soundLabel
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsSearchTarget
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.NotificationsViewModel
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.PrivacyViewModel
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.SettingsViewModel
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.searchSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.drinkless.tdlib.TdApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsFeaturesTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun privacySettingKeysRoundTripWithTdApi() {
        PrivacySettingKey.entries.forEach { key ->
            assertEquals(key, key.toTdSetting().toKey())
        }
    }

    @Test fun privacyRulesSummaryAndWithAudiencePreserveExceptions() {
        val rules = arrayOf<TdApi.UserPrivacySettingRule>(
            TdApi.UserPrivacySettingRuleAllowUsers(longArrayOf(1L, 2L)),
            TdApi.UserPrivacySettingRuleRestrictUsers(longArrayOf(3L)),
            TdApi.UserPrivacySettingRuleAllowContacts(),
            TdApi.UserPrivacySettingRuleRestrictAll(),
        )
        val summary = rules.toSummary()
        assertEquals(PrivacyRuleKind.Contacts, summary.audience)
        assertEquals(2, summary.allowExceptions)
        assertEquals(1, summary.restrictExceptions)
        assertEquals("My contacts (+2, -1)", summary.displayLabel())

        val updated = rules.withAudience(PrivacyRuleKind.Nobody)
        val updatedSummary = updated.toSummary()
        assertEquals(PrivacyRuleKind.Nobody, updatedSummary.audience)
        assertEquals(2, updatedSummary.allowExceptions)
        assertEquals(1, updatedSummary.restrictExceptions)
    }

    @Test fun scopeNotificationCopyPreservesUntouchedFields() {
        val original = TdApi.ScopeNotificationSettings(
            0,
            42L,
            true,
            false,
            true,
            99L,
            false,
            true,
            false,
        )
        val copied = original.copyWith { muteFor = Int.MAX_VALUE }
        assertEquals(Int.MAX_VALUE, copied.muteFor)
        assertEquals(42L, copied.soundId)
        assertTrue(copied.showPreview)
        assertFalse(copied.useDefaultMuteStories)
        assertTrue(copied.muteStories)
        assertEquals(99L, copied.storySoundId)
        assertFalse(copied.showStoryPoster)
        assertTrue(copied.disablePinnedMessageNotifications)
        assertFalse(copied.disableMentionNotifications)

        val domain = copied.toScopeSettings(NotificationScope.GroupChats)
        assertFalse(domain.enabled)
        assertTrue(domain.disablePinned)
        assertFalse(domain.disableMentions)
    }

    @Test fun sessionMappingAndFormatters() {
        val td = TdApi.Session().apply {
            id = 77L
            applicationName = "Xenora"
            applicationVersion = "1.0"
            deviceModel = "Pixel Tablet"
            platform = "Android"
            systemVersion = "15"
            location = "Bengaluru, IN"
            ipAddress = "127.0.0.1"
            lastActiveDate = 1_700_000_000
            isCurrent = true
            isOfficialApplication = false
        }
        val mapped = td.toActiveSession()
        assertEquals(77L, mapped.id)
        assertEquals("Pixel Tablet", mapped.deviceModel)
        assertTrue(mapped.isCurrent)

        assertEquals("1 month", formatAccountTtl(30))
        assertEquals("6 months", formatAccountTtl(180))
        assertEquals("1 year", formatAccountTtl(365))

        val sounds = listOf(NotificationSoundItem(5L, "Chime"))
        assertEquals("Default sound", soundLabel(-1L, sounds))
        assertEquals("No sound", soundLabel(0L, sounds))
        assertEquals("Chime", soundLabel(5L, sounds))
        assertEquals(
            "Muted",
            scopeSummary(ChatScopeNotificationSettings(NotificationScope.PrivateChats, enabled = false), sounds),
        )
        assertEquals(
            "On · Previews on · Chime",
            scopeSummary(ChatScopeNotificationSettings(NotificationScope.PrivateChats, enabled = true, showPreview = true, soundId = 5L), sounds),
        )
    }

    @Test fun privacyViewModelUpdatesRulesAndRollsBackReadDateOnError() = runTest {
        val rulesFlow = MutableStateFlow(
            mapOf(PrivacySettingKey.LastSeen to PrivacyRuleSummary(PrivacyRuleKind.Everyone)),
        )
        var failReadDate = false
        val repo = object : PrivacySecurityRepository {
            override fun observePrivacyRules(): Flow<Map<PrivacySettingKey, PrivacyRuleSummary>> = rulesFlow
            override suspend fun setPrivacyRule(key: PrivacySettingKey, audience: PrivacyRuleKind) {
                rulesFlow.value = rulesFlow.value + (key to PrivacyRuleSummary(audience))
            }
            override suspend fun loadSecuritySummary() = SecuritySummary(
                hasPassword = true,
                accountTtlDays = 180,
                showReadDate = true,
                sessions = listOf(ActiveSession(1L, "Xenora", "1.0", "Phone", "Android", "15", "IN", "1.1.1.1", 10, true, false)),
                blockedCount = 1,
                blockedSenders = listOf(BlockedSender(9L, true, "Spammer", "spam")),
            )
            override suspend fun setShowReadDate(show: Boolean) {
                if (failReadDate) throw AppException("Premium required")
            }
            override suspend fun setAccountTtlDays(days: Int) = Unit
            override suspend fun terminateSession(sessionId: Long) = Unit
            override suspend fun terminateAllOtherSessions() = Unit
            override suspend fun unblockSender(sender: BlockedSender) = Unit
        }

        val vm = PrivacyViewModel(repo)
        advanceUntilIdle()

        val initial = vm.state.first { !it.loading }
        assertEquals(PrivacyRuleKind.Everyone, initial.rules[PrivacySettingKey.LastSeen]?.audience)
        assertTrue(initial.security.showReadDate)

        vm.setAudience(PrivacySettingKey.LastSeen, PrivacyRuleKind.Contacts)
        advanceUntilIdle()
        assertEquals(PrivacyRuleKind.Contacts, vm.state.first { it.rules[PrivacySettingKey.LastSeen]?.audience == PrivacyRuleKind.Contacts }.rules[PrivacySettingKey.LastSeen]?.audience)

        failReadDate = true
        vm.setShowReadDate(false)
        advanceUntilIdle()
        val afterError = vm.state.first { it.error != null }
        assertTrue(afterError.security.showReadDate)
        assertEquals("Premium required", afterError.error)
    }

    @Test fun notificationsViewModelTogglesScopesAndResets() = runTest {
        val scopesFlow = MutableStateFlow(
            NotificationScope.entries.associateWith { ChatScopeNotificationSettings(it) },
        )
        var resetCalled = false
        val notifRepo = object : NotificationSettingsRepository {
            override fun observeScopeSettings(): Flow<Map<NotificationScope, ChatScopeNotificationSettings>> = scopesFlow
            override suspend fun refreshScopes() = Unit
            override suspend fun savedSounds() = listOf(NotificationSoundItem(12L, "Ping"))
            override suspend fun setScopeEnabled(scope: NotificationScope, enabled: Boolean) {
                val cur = scopesFlow.value.getValue(scope)
                scopesFlow.value = scopesFlow.value + (scope to cur.copy(enabled = enabled))
            }
            override suspend fun setShowPreview(scope: NotificationScope, showPreview: Boolean) {
                val cur = scopesFlow.value.getValue(scope)
                scopesFlow.value = scopesFlow.value + (scope to cur.copy(showPreview = showPreview))
            }
            override suspend fun setSound(scope: NotificationScope, soundId: Long) {
                val cur = scopesFlow.value.getValue(scope)
                scopesFlow.value = scopesFlow.value + (scope to cur.copy(soundId = soundId))
            }
            override suspend fun setDisablePinned(scope: NotificationScope, disablePinned: Boolean) = Unit
            override suspend fun setDisableMentions(scope: NotificationScope, disableMentions: Boolean) = Unit
            override suspend fun resetAllNotifications() {
                resetCalled = true
                scopesFlow.value = NotificationScope.entries.associateWith { ChatScopeNotificationSettings(it) }
            }
        }
        val appSettingsFlow = MutableStateFlow(AppSettings())
        val settingsRepo = object : SettingsRepository {
            override val settings: StateFlow<AppSettings> = appSettingsFlow
            override fun setThemeMode(mode: ThemeMode) { appSettingsFlow.value = appSettingsFlow.value.copy(themeMode = mode) }
            override fun setCallNotifications(enabled: Boolean) { appSettingsFlow.value = appSettingsFlow.value.copy(callNotifications = enabled) }
            override fun setCallRingtone(enabled: Boolean) { appSettingsFlow.value = appSettingsFlow.value.copy(callRingtone = enabled) }
            override fun setCallVibrate(enabled: Boolean) { appSettingsFlow.value = appSettingsFlow.value.copy(callVibrate = enabled) }
            override fun setInAppSounds(enabled: Boolean) { appSettingsFlow.value = appSettingsFlow.value.copy(inAppSounds = enabled) }
            override fun setInAppVibrate(enabled: Boolean) { appSettingsFlow.value = appSettingsFlow.value.copy(inAppVibrate = enabled) }
            override fun setInAppPreview(enabled: Boolean) { appSettingsFlow.value = appSettingsFlow.value.copy(inAppPreview = enabled) }
            override fun resetNotificationPreferences() { appSettingsFlow.value = AppSettings(themeMode = appSettingsFlow.value.themeMode) }
            override fun setSecretKeyVerified(secretChatId: Int, fingerprint: String?) = Unit
        }

        val vm = NotificationsViewModel(notifRepo, ManageAppSettings(settingsRepo))
        advanceUntilIdle()

        val loaded = vm.state.first { !it.loading }
        assertEquals(listOf(NotificationSoundItem(12L, "Ping")), loaded.sounds)

        vm.setScopeEnabled(NotificationScope.GroupChats, false)
        vm.setSound(NotificationScope.PrivateChats, 12L)
        vm.setCallNotifications(false)
        vm.setInAppSounds(false)
        advanceUntilIdle()

        val modified = vm.state.first { !it.appSettings.callNotifications && it.scopes[NotificationScope.GroupChats]?.enabled == false }
        assertEquals(12L, modified.scopes[NotificationScope.PrivateChats]?.soundId)
        assertFalse(modified.appSettings.inAppSounds)

        vm.confirmReset()
        advanceUntilIdle()
        val afterReset = vm.state.first { it.appSettings.callNotifications && it.scopes[NotificationScope.GroupChats]?.enabled == true }
        assertTrue(resetCalled)
        assertTrue(afterReset.appSettings.inAppSounds)
        assertNull(afterReset.error)
    }

    @Test fun settingsSearchAndViewModelExposeMatches() = runTest {
        assertTrue(searchSettings("   ").isEmpty())
        assertTrue(searchSettings("dark").any { it.target == SettingsSearchTarget.Appearance })
        assertTrue(searchSettings("sessions").any { it.target == SettingsSearchTarget.Privacy })
        assertTrue(searchSettings("ringtone").any { it.target == SettingsSearchTarget.Notifications })
        assertTrue(searchSettings("licenses").any { it.target == SettingsSearchTarget.Licenses })

        val appSettingsFlow = MutableStateFlow(AppSettings(themeMode = ThemeMode.Dark))
        val settingsRepo = object : SettingsRepository {
            override val settings: StateFlow<AppSettings> = appSettingsFlow
            override fun setThemeMode(mode: ThemeMode) { appSettingsFlow.value = appSettingsFlow.value.copy(themeMode = mode) }
            override fun setCallNotifications(enabled: Boolean) = Unit
            override fun setCallRingtone(enabled: Boolean) = Unit
            override fun setCallVibrate(enabled: Boolean) = Unit
            override fun setInAppSounds(enabled: Boolean) = Unit
            override fun setInAppVibrate(enabled: Boolean) = Unit
            override fun setInAppPreview(enabled: Boolean) = Unit
            override fun resetNotificationPreferences() = Unit
            override fun setSecretKeyVerified(secretChatId: Int, fingerprint: String?) = Unit
        }

        val vm = SettingsViewModel(ManageAppSettings(settingsRepo))
        advanceUntilIdle()
        vm.setQuery("sound")
        advanceUntilIdle()

        val ui = vm.state.first { it.query == "sound" }
        assertEquals(ThemeMode.Dark, ui.settings.themeMode)
        assertTrue(ui.searchResults.any { it.target == SettingsSearchTarget.Notifications })
    }
}
