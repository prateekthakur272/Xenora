package io.github.prateekthakur272.xenora.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.prateekthakur272.xenora.domain.model.AppSettings
import io.github.prateekthakur272.xenora.domain.model.ThemeMode
import io.github.prateekthakur272.xenora.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps the app's settings in a small preferences file; read once at start so there is no flash of the wrong theme. */
@Singleton
class SettingsRepositoryImpl @Inject constructor(@ApplicationContext context: Context) : SettingsRepository {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        AppSettings(
            themeMode = prefs.getString(KEY_THEME, null)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.System,
            callNotifications = prefs.getBoolean(KEY_CALL_NOTIFICATIONS, true),
            callRingtone = prefs.getBoolean(KEY_CALL_RINGTONE, true),
            callVibrate = prefs.getBoolean(KEY_CALL_VIBRATE, true),
            inAppSounds = prefs.getBoolean(KEY_IN_APP_SOUNDS, true),
            inAppVibrate = prefs.getBoolean(KEY_IN_APP_VIBRATE, true),
            inAppPreview = prefs.getBoolean(KEY_IN_APP_PREVIEW, true),
            verifiedSecretKeys = loadVerifiedKeys(prefs),
        ),
    )
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    override fun setCallNotifications(enabled: Boolean) =
        updateBool(KEY_CALL_NOTIFICATIONS, enabled) { copy(callNotifications = enabled) }

    override fun setCallRingtone(enabled: Boolean) =
        updateBool(KEY_CALL_RINGTONE, enabled) { copy(callRingtone = enabled) }

    override fun setCallVibrate(enabled: Boolean) =
        updateBool(KEY_CALL_VIBRATE, enabled) { copy(callVibrate = enabled) }

    override fun setInAppSounds(enabled: Boolean) =
        updateBool(KEY_IN_APP_SOUNDS, enabled) { copy(inAppSounds = enabled) }

    override fun setInAppVibrate(enabled: Boolean) =
        updateBool(KEY_IN_APP_VIBRATE, enabled) { copy(inAppVibrate = enabled) }

    override fun setInAppPreview(enabled: Boolean) =
        updateBool(KEY_IN_APP_PREVIEW, enabled) { copy(inAppPreview = enabled) }

    override fun resetNotificationPreferences() {
        prefs.edit()
            .remove(KEY_CALL_NOTIFICATIONS)
            .remove(KEY_CALL_RINGTONE)
            .remove(KEY_CALL_VIBRATE)
            .remove(KEY_IN_APP_SOUNDS)
            .remove(KEY_IN_APP_VIBRATE)
            .remove(KEY_IN_APP_PREVIEW)
            .apply()
        _settings.value = AppSettings(
            themeMode = _settings.value.themeMode,
            verifiedSecretKeys = _settings.value.verifiedSecretKeys,
        )
    }

    override fun setSecretKeyVerified(secretChatId: Int, fingerprint: String?) {
        val next = if (fingerprint.isNullOrBlank()) {
            _settings.value.verifiedSecretKeys - secretChatId
        } else {
            _settings.value.verifiedSecretKeys + (secretChatId to fingerprint)
        }
        val encoded = next.entries.mapTo(HashSet()) { (id, fp) -> "$id:$fp" }
        prefs.edit().putStringSet(KEY_VERIFIED_SECRET_KEYS, encoded).apply()
        _settings.value = _settings.value.copy(verifiedSecretKeys = next)
    }

    private inline fun updateBool(key: String, value: Boolean, transform: AppSettings.() -> AppSettings) {
        prefs.edit().putBoolean(key, value).apply()
        _settings.value = _settings.value.transform()
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_CALL_NOTIFICATIONS = "call_notifications"
        const val KEY_CALL_RINGTONE = "call_ringtone"
        const val KEY_CALL_VIBRATE = "call_vibrate"
        const val KEY_IN_APP_SOUNDS = "in_app_sounds"
        const val KEY_IN_APP_VIBRATE = "in_app_vibrate"
        const val KEY_IN_APP_PREVIEW = "in_app_preview"
        const val KEY_VERIFIED_SECRET_KEYS = "verified_secret_keys"

        fun loadVerifiedKeys(prefs: android.content.SharedPreferences): Map<Int, String> {
            val raw = prefs.getStringSet(KEY_VERIFIED_SECRET_KEYS, null).orEmpty()
            return buildMap {
                for (entry in raw) {
                    val sep = entry.indexOf(':')
                    if (sep <= 0) continue
                    val id = entry.substring(0, sep).toIntOrNull() ?: continue
                    val fp = entry.substring(sep + 1)
                    if (fp.isNotBlank()) put(id, fp)
                }
            }
        }
    }
}
