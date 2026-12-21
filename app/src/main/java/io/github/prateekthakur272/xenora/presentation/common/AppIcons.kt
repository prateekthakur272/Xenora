package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import io.github.prateekthakur272.xenora.R

/**
 * Every icon in the app, in one place: a custom set of 24dp rounded line icons, one vector drawable per icon
 * (`res/drawable/ic_action_*.xml`). The three tabs also have a filled twin for when they are selected. To restyle an
 * icon, edit its XML; to swap the whole set, change this file only. Arrows, send, reply and log out mirror in
 * right-to-left languages.
 */
internal object AppIcons {
    val Back: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_back)
    val ChevronRight: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_chevron_right)
    val More: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_more)
    val Search: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_search)
    val Close: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_close)
    val Check: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_check)
    val DropDown: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_dropdown)
    val ArrowDown: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_arrow_down)
    val Chats: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_chats)
    val ChatsSelected: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_chats_selected)
    val NewChat: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_new_chat)
    val Contacts: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_contacts)
    val ContactsSelected: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_contacts_selected)
    val Settings: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_settings)
    val SettingsSelected: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_settings_selected)
    val Add: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_add)
    val Edit: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_edit)
    val Delete: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_delete)
    val ClearChat: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_clear_chat)
    val RemoveContact: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_remove_contact)
    val Send: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_send)
    val Reply: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_reply)
    val Copy: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_copy)
    val Attach: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_attach)
    val Camera: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_camera)
    val Message: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_chats)
    val LogOut: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_logout)
    val Bell: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_bell)
    val BellOff: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_bell_off)
    val Archive: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_archive)
    val Unarchive: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_unarchive)
    val MarkRead: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_mark_read)
    val MarkUnread: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_mark_unread)
    val Pin: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_pin)
    val Bookmark: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_bookmark)
    val Info: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_info)
    val Star: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_star)

    // More actions
    val Forward: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_forward)
    val Share: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_share)
    val Unmute: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_volume)
    val Mute: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_volume_off)
    val Mic: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_mic)
    val MicOff: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_mic_off)
    val Emoji: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_emoji)
    val Image: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_image)
    val File: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_file)
    val Phone: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_phone)
    val Video: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_video)
    val Link: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_link)
    val Download: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_download)
    val Upload: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_upload)
    val Block: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_block)
    val Flag: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_flag)
    val Location: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_location)
    val CheckCircle: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_check_circle)
    val Clock: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_clock)
    val Lock: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_lock)
    val Sun: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_sun)
    val Moon: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_moon)
    val Contrast: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_action_contrast)
}
