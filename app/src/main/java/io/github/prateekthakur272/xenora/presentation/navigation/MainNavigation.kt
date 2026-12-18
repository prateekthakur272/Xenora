package io.github.prateekthakur272.xenora.presentation.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.greyPageCardColor
import io.github.prateekthakur272.xenora.presentation.media.Avatar

/** The four top-level places in the signed-in app. */
enum class MainTab(val label: String) { Chats("Chats"), Contacts("Contacts"), Settings("Settings"), Profile("Profile") }

/** Room the bottom bar takes at the bottom of the screen; scrolling lists add this as bottom padding so nothing hides behind it. */
val LocalNavBarInset = compositionLocalOf { 0.dp }

/** Height of the bar itself, without the system navigation bar. */
internal val NavBarHeight: Dp = 80.dp

/** Line icon when idle, filled when selected. Profile has none: it is drawn as the user's own avatar. */
@Composable
private fun MainTab.icon(selected: Boolean): ImageVector? = when (this) {
    MainTab.Chats -> if (selected) AppIcons.ChatsSelected else AppIcons.Chats
    MainTab.Contacts -> if (selected) AppIcons.ContactsSelected else AppIcons.Contacts
    MainTab.Settings -> if (selected) AppIcons.SettingsSelected else AppIcons.Settings
    MainTab.Profile -> null
}

/**
 * The bottom bar: Material 3's standard [NavigationBar], docked to the bottom edge with four items, coloured from the
 * app theme: the same card colour as the pages around it, and the brand blue for the selected item and its pill. The
 * only additions are the unread badge on Chats and your own avatar as the Profile icon.
 */
@Composable
internal fun MainBottomBar(
    selected: MainTab,
    myAvatarFileId: Int?,
    myName: String,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    unreadChats: Int = 0,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
    // A thin line separates the bar from the content above it.
    HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
    NavigationBar(containerColor = greyPageCardColor(), tonalElevation = 0.dp) {
        MainTab.entries.forEach { tab ->
            val isSelected = tab == selected
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(tab) },
                icon = {
                    val badge = if (tab == MainTab.Chats) unreadChats else 0
                    BadgedBox(badge = { if (badge > 0) Badge { Text(if (badge > 99) "99+" else badge.toString()) } }) {
                        val icon = tab.icon(isSelected)
                        if (icon != null) Icon(icon, tab.label) else Avatar(myAvatarFileId, myName, 26.dp)
                    }
                },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = colors.primaryContainer,
                    selectedIconColor = colors.primary,
                    selectedTextColor = colors.primary,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant,
                ),
            )
        }
    }
    }
}
