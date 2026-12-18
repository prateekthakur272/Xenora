package io.github.prateekthakur272.xenora.domain.model

/** Which colours the app uses: follow the phone, or always light or dark. */
enum class ThemeMode { System, Light, Dark }

/** Settings of the app itself (not of the Telegram account). */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val callNotifications: Boolean = true,
    val callRingtone: Boolean = true,
    val callVibrate: Boolean = true,
    val inAppSounds: Boolean = true,
    val inAppVibrate: Boolean = true,
    val inAppPreview: Boolean = true,
    /** Fingerprints verified by the user per secretChatId (`secretChatId -> keyHexFingerprint`). */
    val verifiedSecretKeys: Map<Int, String> = emptyMap(),
)
