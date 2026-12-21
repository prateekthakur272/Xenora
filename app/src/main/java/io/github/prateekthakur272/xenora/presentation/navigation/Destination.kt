package io.github.prateekthakur272.xenora.presentation.navigation

import kotlinx.serialization.Serializable

/**
 * Every place the app can navigate to, as a type: the typed entry for navigation. Navigation Compose turns
 * each class into a route and arguments are constructor parameters, so a wrong or missing argument is a
 * compile error. The app has nested graphs: [AuthGraph] (signed out), [MainGraph] (signed in), and
 * [SettingsGraph] (nested inside [MainGraph] for Settings and all its sub-screens). Add new screens here.
 */
@Serializable
sealed interface Destination {

    // ---- Graphs ----

    /** Everything a signed-out user can see. */
    @Serializable data object AuthGraph : Destination

    /** Everything a signed-in user can see. */
    @Serializable data object MainGraph : Destination

    /** Bottom-navigation tab sub-graphs inside [MainGraph]. */
    @Serializable data object ChatsGraph : Destination
    @Serializable data object ContactsGraph : Destination
    @Serializable data object CallsGraph : Destination
    /** Settings hub and all its sub-screens (Account, Appearance, Privacy & Security, Notifications, Licenses). */
    @Serializable data object SettingsGraph : Destination
    @Serializable data object ProfileGraph : Destination

    // ---- Unauthenticated: the login flow. Which one shows follows Telegram's login step. ----

    @Serializable data object Phone : Destination
    @Serializable data object Qr : Destination
    @Serializable data object Code : Destination
    @Serializable data object Email : Destination
    @Serializable data object EmailCode : Destination
    @Serializable data object Password : Destination
    @Serializable data object Register : Destination
    /** Dead ends: signed out, failed, or a login Telegram wants paid for. */
    @Serializable data object Status : Destination

    // ---- Authenticated ----

    /** Chat list. On wide windows it also shows the "select a chat" pane. */
    @Serializable data object Chats : Destination

    /** The user's contacts, to start a chat with one. */
    @Serializable data object Contacts : Destination

    /** Call history: voice and video calls, newest first. */
    @Serializable data object Calls : Destination

    /** Global search: chats, contacts and messages. */
    @Serializable data object Search : Destination

    /** A conversation. On wide windows it is the detail pane next to the list. */
    @Serializable data class Chat(val chatId: Long) : Destination

    /** Another person's profile. For a private chat, [chatId] defaults to [userId]; secret chats pass their own [chatId]. */
    @Serializable data class UserProfile(val userId: Long, val chatId: Long? = null) : Destination

    /** The signed-in user's own profile: edit details, log out. */
    @Serializable data object MyProfile : Destination

    // ---- Settings (SettingsGraph) ----

    @Serializable data object Settings : Destination
    @Serializable data object AccountSettings : Destination
    @Serializable data object AppearanceSettings : Destination
    @Serializable data object PrivacySettings : Destination
    @Serializable data object NotificationSettings : Destination
    /** Third-party open-source libraries used by the app. */
    @Serializable data object Licenses : Destination
    /** Full license notice and details for a single open-source library. */
    @Serializable data class LicenseDetail(val libraryId: String) : Destination
}
