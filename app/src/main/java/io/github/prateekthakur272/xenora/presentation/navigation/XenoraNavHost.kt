package io.github.prateekthakur272.xenora.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.prateekthakur272.xenora.domain.model.AuthStep
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.WithBack
import io.github.prateekthakur272.xenora.presentation.features.auth.screen.EmailCodeScreen
import io.github.prateekthakur272.xenora.presentation.features.auth.screen.EmailLoginScreen
import io.github.prateekthakur272.xenora.presentation.features.auth.screen.LoginStatusScreen
import io.github.prateekthakur272.xenora.presentation.features.auth.screen.PhoneLoginScreen
import io.github.prateekthakur272.xenora.presentation.features.auth.screen.QRLoginScreen
import io.github.prateekthakur272.xenora.presentation.features.auth.screen.RegistrationScreen
import io.github.prateekthakur272.xenora.presentation.features.auth.screen.TwoStepPasswordScreen
import io.github.prateekthakur272.xenora.presentation.features.auth.screen.VerificationCodeScreen
import io.github.prateekthakur272.xenora.presentation.features.auth.viewmodel.AuthViewModel
import io.github.prateekthakur272.xenora.presentation.features.calls.screen.CallsScreen
import io.github.prateekthakur272.xenora.presentation.features.chat.screen.ChatScreen
import io.github.prateekthakur272.xenora.presentation.features.chatlist.screen.ChatListScreen
import io.github.prateekthakur272.xenora.presentation.features.chatlist.viewmodel.ChatListViewModel
import io.github.prateekthakur272.xenora.presentation.features.contacts.screen.ContactsScreen
import io.github.prateekthakur272.xenora.presentation.features.profile.screen.MyProfileScreen
import io.github.prateekthakur272.xenora.presentation.features.profile.screen.UserProfileScreen
import io.github.prateekthakur272.xenora.presentation.features.search.screen.SearchScreen
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.AccountSettingsScreen
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.AppearanceSettingsScreen
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.LicenseDetailContent
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.LicenseDetailScreen
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.LicensesContent
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.LicensesScreen
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.NotificationSettingsScreen
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.PrivacySettingsScreen
import io.github.prateekthakur272.xenora.presentation.features.settings.screen.SettingsScreen
import io.github.prateekthakur272.xenora.presentation.features.settings.state.LicenseDetailUiState
import io.github.prateekthakur272.xenora.presentation.features.settings.state.LicensesActions
import io.github.prateekthakur272.xenora.presentation.features.settings.state.SettingsSection
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.LicensesViewModel

/**
 * The app's navigation. One [NavHost] with two nested graphs:
 *  - [Destination.AuthGraph]: the login flow (signed out)
 *  - [Destination.MainGraph]: chats (signed in)
 *
 * Telegram's login state is the source of truth. The graph and screen on show follow it ([AuthStep.destination]),
 * so signing in or out switches graphs and clears the other one from the back stack. Every destination is a type
 * in [Destination]; motion for all of them is decided in one place, [motion].
 */
@Composable
fun XenoraNavHost(
    modifier: Modifier = Modifier,
    pendingChatId: Long? = null,
    onConsumedPendingChat: () -> Unit = {},
    auth: AuthViewModel = hiltViewModel(),
) {
    val step = auth.state.collectAsStateWithLifecycle().value.step
    if (step is AuthStep.Loading) {
        // Only until Telegram reports its first real step; later blips are hidden by AuthViewModel.
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { AppLoader(size = 38.dp, strokeWidth = 3.dp) }
    } else {
        AppNavHost(auth, step, pendingChatId, onConsumedPendingChat, modifier)
    }
}

@Composable
private fun AppNavHost(
    auth: AuthViewModel,
    step: AuthStep,
    pendingChatId: Long?,
    onConsumedPendingChat: () -> Unit,
    modifier: Modifier,
) {
    val nav = rememberNavController()

    // Resume wherever Telegram left off (it remembers a half-finished login, or a finished one).
    val first = remember { step.destination() ?: Destination.Phone }
    val signedIn = first == Destination.MainGraph

    val target = step.destination()
    LaunchedEffect(target) { if (target != null) nav.goTo(target) }
    LaunchedEffect(target, pendingChatId) {
        if (target == Destination.MainGraph && pendingChatId != null && pendingChatId != 0L) {
            nav.navigate(Destination.Chat(pendingChatId)) {
                popUpTo<Destination.Chats> { inclusive = false }
                launchSingleTop = true
            }
            onConsumedPendingChat()
        }
    }

    val motion = rememberMotion(rememberUpdatedState(isWide()))
    val wide = isWide()
    // Host the NavHost and a single persistent bottom bar together so navigating on phones
    // never recreates or slides the bottom bar per destination.
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavHost(
            navController = nav,
            startDestination = if (signedIn) Destination.MainGraph else Destination.AuthGraph,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { motion.enter(this) },
            exitTransition = { motion.exit(this) },
            popEnterTransition = { motion.popEnter(this) },
            popExitTransition = { motion.popExit(this) },
            // Same as a normal pop, so the system back gesture doesn't scale the screen toward a corner.
            predictivePopEnterTransition = { motion.popEnter(this) },
            predictivePopExitTransition = { motion.popExit(this) },
        ) {
            authGraph(auth, start = if (signedIn) Destination.Phone else first)
            mainGraph(nav)
        }
        MainBottomBarOverlay(
            nav = nav,
            wide = wide,
            modifier = Modifier.align(if (wide) Alignment.BottomStart else Alignment.BottomCenter),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Unauthenticated graph: the login flow
// ---------------------------------------------------------------------------------------------

private fun NavGraphBuilder.authGraph(auth: AuthViewModel, start: Destination) {
    navigation<Destination.AuthGraph>(startDestination = start) {
        // Screens read state themselves so this builder only captures the (stable) ViewModel.
        composable<Destination.Phone> {
            val ui by auth.state.collectAsStateWithLifecycle()
            PhoneLoginScreen(ui.busy, ui.error, auth::submitPhone, auth::useQr)
        }
        composable<Destination.Qr> {
            val ui by auth.state.collectAsStateWithLifecycle()
            BackHandler { auth.cancelLogin() }
            WithBack(auth::cancelLogin, ui.busy) {
                (ui.step as? AuthStep.ConfirmOnOtherDevice)?.let { QRLoginScreen(it.link, auth::cancelLogin) }
            }
        }
        composable<Destination.Code> {
            val ui by auth.state.collectAsStateWithLifecycle()
            BackHandler { auth.cancelLogin() }
            WithBack(auth::cancelLogin, ui.busy) {
                (ui.step as? AuthStep.EnterCode)?.let {
                    VerificationCodeScreen(it, ui.busy, ui.error, auth::submitCode, auth::resendCode, auth::cancelLogin)
                }
            }
        }
        composable<Destination.Email> {
            val ui by auth.state.collectAsStateWithLifecycle()
            BackHandler { auth.cancelLogin() }
            WithBack(auth::cancelLogin, ui.busy) { EmailLoginScreen(ui.busy, ui.error, auth::submitEmail, googleAllowed(ui.step), auth::submitGoogleToken, auth::showError) }
        }
        composable<Destination.EmailCode> {
            val ui by auth.state.collectAsStateWithLifecycle()
            BackHandler { auth.cancelLogin() }
            WithBack(auth::cancelLogin, ui.busy) { EmailCodeScreen(ui.busy, ui.error, auth::submitEmailCode, googleAllowed(ui.step), auth::submitGoogleToken, auth::showError) }
        }
        composable<Destination.Password> {
            val ui by auth.state.collectAsStateWithLifecycle()
            BackHandler { auth.cancelLogin() }
            WithBack(auth::cancelLogin, ui.busy) {
                val hint = (ui.step as? AuthStep.EnterPassword)?.hint.orEmpty()
                TwoStepPasswordScreen(hint, ui.busy, ui.error, auth::submitPassword)
            }
        }
        composable<Destination.Register> {
            val ui by auth.state.collectAsStateWithLifecycle()
            BackHandler { auth.cancelLogin() }
            WithBack(auth::cancelLogin, ui.busy) { RegistrationScreen(ui.busy, ui.error, auth::register) }
        }
        composable<Destination.Status> {
            val ui by auth.state.collectAsStateWithLifecycle()
            BackHandler { auth.restart() }
            LoginStatusScreen(ui.step, auth::restart)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Authenticated graph: chats. Phones show one screen at a time; wide windows show list + detail.
// ---------------------------------------------------------------------------------------------

private fun NavGraphBuilder.mainGraph(nav: NavHostController) {
    navigation<Destination.MainGraph>(startDestination = Destination.ChatsGraph) {
        chatsGraph(nav)
        contactsGraph(nav)
        callsGraph(nav)
        settingsGraph(nav)
        profileGraph(nav)
    }
}

private fun NavGraphBuilder.chatsGraph(nav: NavHostController) {
    navigation<Destination.ChatsGraph>(startDestination = Destination.Chats) {
        composable<Destination.Chats> { entry ->
            MainShell(barOnPhone = true) { ChatsLayout(nav, entry, selectedChatId = null, detail = null) }
        }
        composable<Destination.Chat> { entry ->
            val id = entry.toRoute<Destination.Chat>().chatId
            MainShell(barOnPhone = false) {
                ChatsLayout(nav, entry, selectedChatId = id, detail = { wide ->
                    ChatScreen(
                        onBack = { nav.popBackStack() },
                        showBack = !wide,
                        onOpenProfile = { userId -> nav.navigate(Destination.UserProfile(userId, chatId = id)) },
                    )
                })
            }
        }
        composable<Destination.UserProfile> { entry ->
            val route = entry.toRoute<Destination.UserProfile>()
            MainShell(barOnPhone = false) {
                ChatsLayout(nav, entry, selectedChatId = route.chatId ?: route.userId, detail = {
                    UserProfileScreen(
                        onBack = { nav.popBackStack() },
                        onOpenChat = { chatId -> nav.navigate(Destination.Chat(chatId)) { popUpTo<Destination.Chats> { inclusive = false } } },
                    )
                })
            }
        }
        composable<Destination.Search> {
            MainShell(barOnPhone = false) {
                val wide = isWide()
                val open: (Long) -> Unit = { id ->
                    // On wide windows the open chat replaces itself in the stack; on phones Back returns to the results.
                    if (wide) nav.navigate(Destination.Chat(id)) { popUpTo<Destination.Chats> { inclusive = false }; launchSingleTop = true }
                    else nav.navigate(Destination.Chat(id))
                }
                val search: @Composable () -> Unit = { SearchScreen(onBack = { nav.popBackStack() }, onOpenChat = open) }
                if (wide) {
                    TwoPane(
                        listWidth = listPaneWidth(LocalConfiguration.current.screenWidthDp),
                        list = search,
                        detail = { EmptyState(Illustration.SelectChat, "Select a chat", subtitle = "Pick a result to open it here.") },
                    )
                } else search()
            }
        }
    }
}

private fun NavGraphBuilder.contactsGraph(nav: NavHostController) {
    navigation<Destination.ContactsGraph>(startDestination = Destination.Contacts) {
        composable<Destination.Contacts> {
            MainShell(barOnPhone = true) {
                val openChat: (Long) -> Unit = { chatId -> nav.navigate(Destination.Chat(chatId)) { popUpTo<Destination.Chats> { inclusive = false } } }
                if (isWide()) {
                    TwoPane(
                        listWidth = listPaneWidth(LocalConfiguration.current.screenWidthDp),
                        list = { ContactsScreen(onOpenChat = openChat) },
                        detail = { EmptyState(Illustration.SelectChat, "Pick a contact", subtitle = "Choose someone from your contacts to start chatting.") },
                    )
                } else {
                    ContactsScreen(onOpenChat = openChat)
                }
            }
        }
    }
}

private fun NavGraphBuilder.callsGraph(nav: NavHostController) {
    navigation<Destination.CallsGraph>(startDestination = Destination.Calls) {
        composable<Destination.Calls> {
            MainShell(barOnPhone = true) {
                val openChat: (Long) -> Unit = { chatId -> nav.navigate(Destination.Chat(chatId)) { popUpTo<Destination.Chats> { inclusive = false } } }
                if (isWide()) {
                    TwoPane(
                        listWidth = listPaneWidth(LocalConfiguration.current.screenWidthDp),
                        list = { CallsScreen(onOpenChat = openChat) },
                        detail = { EmptyState(Illustration.SelectChat, "Your calls", subtitle = "Tap a call to open the chat with that person.") },
                    )
                } else {
                    CallsScreen(onOpenChat = openChat)
                }
            }
        }
    }
}

private fun NavGraphBuilder.profileGraph(nav: NavHostController) {
    navigation<Destination.ProfileGraph>(startDestination = Destination.MyProfile) {
        composable<Destination.MyProfile> {
            MainShell(barOnPhone = true) {
                SidePane("Profile") {
                    MyProfileScreen(
                        onOpenAccount = { nav.navigate(Destination.AccountSettings) { launchSingleTop = true } },
                        onOpenAppearance = { nav.navigate(Destination.AppearanceSettings) { launchSingleTop = true } },
                        onOpenPrivacy = { nav.navigate(Destination.PrivacySettings) { launchSingleTop = true } },
                        onOpenNotifications = { nav.navigate(Destination.NotificationSettings) { launchSingleTop = true } },
                        onOpenLicenses = { nav.navigate(Destination.Licenses) { launchSingleTop = true } },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Settings sub-navigation graph: Settings hub -> Account, Appearance, Privacy, Notifications, Licenses
// ---------------------------------------------------------------------------------------------

private fun NavGraphBuilder.settingsGraph(nav: NavHostController) {
    navigation<Destination.SettingsGraph>(startDestination = Destination.Settings) {
        composable<Destination.Settings> {
            MainShell(barOnPhone = true) {
                SettingsLayout(nav, initialSection = null)
            }
        }
        composable<Destination.AccountSettings> {
            MainShell(barOnPhone = false) {
                SettingsLayout(nav, initialSection = SettingsSection.Account)
            }
        }
        composable<Destination.AppearanceSettings> {
            MainShell(barOnPhone = false) {
                SettingsLayout(nav, initialSection = SettingsSection.Appearance)
            }
        }
        composable<Destination.PrivacySettings> {
            MainShell(barOnPhone = false) {
                SettingsLayout(nav, initialSection = SettingsSection.Privacy)
            }
        }
        composable<Destination.NotificationSettings> {
            MainShell(barOnPhone = false) {
                SettingsLayout(nav, initialSection = SettingsSection.Notifications)
            }
        }
        composable<Destination.Licenses> { entry ->
            MainShell(barOnPhone = false) {
                LicensesLayout(nav, entry, selectedLibraryId = null, detail = null)
            }
        }
        composable<Destination.LicenseDetail> { entry ->
            val id = entry.toRoute<Destination.LicenseDetail>().libraryId
            MainShell(barOnPhone = false) {
                LicensesLayout(nav, entry, selectedLibraryId = id, detail = { wide ->
                    LicenseDetailScreen(onBack = { nav.popBackStack() }, showBack = !wide)
                })
            }
        }
    }
}

/** Breakpoint (Material window size classes): phone below, tablet / desktop window from here up. */
private const val WideMinWidthDp = 600

@Composable
private fun isWide(): Boolean = LocalConfiguration.current.screenWidthDp >= WideMinWidthDp

private fun listPaneWidth(widthDp: Int) = when {
    widthDp >= 1200 -> 400.dp
    widthDp >= 840 -> 360.dp
    else -> 320.dp
}

private fun MainTab.graph(): Destination = when (this) {
    MainTab.Chats -> Destination.ChatsGraph
    MainTab.Contacts -> Destination.ContactsGraph
    MainTab.Calls -> Destination.CallsGraph
    MainTab.Profile -> Destination.ProfileGraph
}

private fun MainTab.startDestination(): Destination = when (this) {
    MainTab.Chats -> Destination.Chats
    MainTab.Contacts -> Destination.Contacts
    MainTab.Calls -> Destination.Calls
    MainTab.Profile -> Destination.MyProfile
}

private fun NavHostController.navigateToTab(tab: MainTab) {
    val activeTab = currentDestination?.bottomBarSpec()?.tab
    if (activeTab == tab) {
        popBackStack(tab.startDestination(), inclusive = false)
        return
    }
    val mainStartId = runCatching { getBackStackEntry<Destination.MainGraph>() }
        .getOrNull()
        ?.let { (it.destination as? NavGraph)?.findStartDestination()?.id }
        ?: graph.findStartDestination().id

    navigate(tab.graph()) {
        popUpTo(mainStartId) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

private data class BottomBarSpec(val tab: MainTab, val barOnPhone: Boolean)

private fun NavDestination?.bottomBarSpec(): BottomBarSpec? = when {
    this == null || !isMain() -> null
    hasRoute<Destination.Chats>() -> BottomBarSpec(MainTab.Chats, barOnPhone = true)
    hasRoute<Destination.Contacts>() -> BottomBarSpec(MainTab.Contacts, barOnPhone = true)
    hasRoute<Destination.Calls>() -> BottomBarSpec(MainTab.Calls, barOnPhone = true)
    hasRoute<Destination.Settings>() -> BottomBarSpec(MainTab.Profile, barOnPhone = true)
    hasRoute<Destination.MyProfile>() -> BottomBarSpec(MainTab.Profile, barOnPhone = true)
    hierarchy.any { it.hasRoute<Destination.ContactsGraph>() } -> BottomBarSpec(MainTab.Contacts, barOnPhone = false)
    hierarchy.any { it.hasRoute<Destination.CallsGraph>() } -> BottomBarSpec(MainTab.Calls, barOnPhone = false)
    hierarchy.any { it.hasRoute<Destination.SettingsGraph>() } -> BottomBarSpec(MainTab.Profile, barOnPhone = false)
    hierarchy.any { it.hasRoute<Destination.ProfileGraph>() } -> BottomBarSpec(MainTab.Profile, barOnPhone = false)
    else -> BottomBarSpec(MainTab.Chats, barOnPhone = false)
}

/**
 * Single persistent bottom bar anchored above [NavHost], observing the back stack directly so tab changes
 * update only the selected item instead of recreating the bar inside each destination.
 */
@Composable
private fun MainBottomBarOverlay(
    nav: NavHostController,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    val currentEntry by nav.currentBackStackEntryAsState()
    val spec = currentEntry?.destination.bottomBarSpec()
    val mainEntry = remember(currentEntry) {
        if (spec != null) runCatching { nav.getBackStackEntry<Destination.MainGraph>() }.getOrNull() else null
    }
    val showBar = mainEntry != null && spec != null && (wide || spec.barOnPhone)

    AnimatedVisibility(
        visible = showBar,
        modifier = modifier,
        enter = slideInVertically(tween(TotalMillis, easing = Emphasized)) { it } + fadeIn(tween(InMillis)),
        exit = slideOutVertically(tween(TotalMillis, easing = Emphasized)) { it } + fadeOut(tween(OutMillis)),
    ) {
        if (mainEntry != null && spec != null) {
            val shell: MainShellViewModel = hiltViewModel(mainEntry)
            val me by shell.me.collectAsStateWithLifecycle()
            val unread by shell.unreadChats.collectAsStateWithLifecycle()
            val onSelect = remember(nav) { { selected: MainTab -> nav.navigateToTab(selected) } }
            val barModifier = if (wide) Modifier.width(listPaneWidth(LocalConfiguration.current.screenWidthDp)) else Modifier.fillMaxWidth()
            MainBottomBar(
                selected = spec.tab,
                myAvatarFileId = me?.avatarFileId,
                myName = me?.fullName.orEmpty(),
                onSelect = onSelect,
                modifier = barModifier,
                unreadChats = unread,
            )
        }
    }
}

/**
 * Provides the bottom bar's inset to each signed-in screen so scrolling lists clear the docked bar cleanly on
 * top-level screens while leaving full height on inner screens during transitions.
 */
@Composable
private fun MainShell(
    barOnPhone: Boolean,
    content: @Composable () -> Unit,
) {
    val showBar = isWide() || barOnPhone
    // Content stops above the bar: the bar's own height plus the system navigation bar under it.
    val inset = NavBarHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    CompositionLocalProvider(LocalNavBarInset provides if (showBar) inset else 0.dp) {
        content()
    }
}

/**
 * A top-level page that lives in the side pane on wide windows, like the chat and contact lists: [content] takes the
 * list-pane column (with the bottom bar under it) and the rest shows an idle prompt. On phones it is simply the screen.
 */
@Composable
private fun SidePane(what: String, content: @Composable () -> Unit) {
    if (isWide()) {
        TwoPane(
            listWidth = listPaneWidth(LocalConfiguration.current.screenWidthDp),
            list = content,
            detail = { EmptyState(Illustration.SelectChat, "Select a chat", subtitle = "Open the Chats tab and pick a conversation. Your $what stays one tap away.") },
        )
    } else {
        content()
    }
}

@Composable
private fun TwoPane(listWidth: Dp, list: @Composable () -> Unit, detail: @Composable () -> Unit) {
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.width(listWidth).fillMaxHeight()) { list() }
        VerticalDivider()
        Box(Modifier.weight(1f).fillMaxHeight()) { detail() }
    }
}

/**
 * The Chats tab's layout. [detail] is the open screen (a chat, a profile) or null for just the list. Phones show
 * the detail full screen, or the list when there is none; wide windows show the list with the detail beside it
 * (a "select a chat" prompt when there is none). Its argument says whether the window is wide.
 */
@Composable
private fun ChatsLayout(nav: NavHostController, entry: NavBackStackEntry, selectedChatId: Long?, detail: (@Composable (wide: Boolean) -> Unit)?) {
    // One list ViewModel for the whole graph, so scroll position, folder tab and search survive switching screens.
    val graphEntry = remember(entry) { nav.getBackStackEntry<Destination.MainGraph>() }
    val list: ChatListViewModel = hiltViewModel(graphEntry)
    val widthDp = LocalConfiguration.current.screenWidthDp
    val wide = widthDp >= WideMinWidthDp

    val listPane: @Composable () -> Unit = {
        ChatListScreen(
            onOpenChat = { id ->
                if (wide) {
                    // Replace the open chat rather than stacking: the stack stays [Chats, Chat].
                    nav.navigate(Destination.Chat(id)) { popUpTo<Destination.Chats> { inclusive = false }; launchSingleTop = true }
                } else {
                    nav.navigate(Destination.Chat(id))
                }
            },
            onNewChat = { nav.navigateToTab(MainTab.Contacts) },
            onOpenSearch = { nav.navigate(Destination.Search) { launchSingleTop = true } },
            selectedChatId = selectedChatId.takeIf { wide },
            viewModel = list,
        )
    }

    when {
        wide -> TwoPane(
            listWidth = listPaneWidth(widthDp),
            list = listPane,
            detail = {
                if (detail == null) EmptyState(
                    Illustration.SelectChat, "Select a chat", subtitle = "Pick a conversation from the list to start messaging.",
                    actionLabel = "New chat", actionIcon = AppIcons.Add, onAction = { nav.navigateToTab(MainTab.Contacts) },
                )
                else detail(true)
            },
        )
        detail == null -> listPane()
        else -> detail(false)
    }
}

@Composable
private fun SettingsLayout(
    nav: NavHostController,
    initialSection: SettingsSection?,
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val wide = widthDp >= WideMinWidthDp
    var wideSection by rememberSaveable(initialSection) {
        mutableStateOf(initialSection ?: SettingsSection.Account)
    }

    if (wide) {
        TwoPane(
            listWidth = listPaneWidth(widthDp),
            list = {
                SettingsScreen(
                    onOpenAccount = { wideSection = SettingsSection.Account },
                    onOpenAppearance = { wideSection = SettingsSection.Appearance },
                    onOpenPrivacy = { wideSection = SettingsSection.Privacy },
                    onOpenNotifications = { wideSection = SettingsSection.Notifications },
                    onOpenLicenses = { nav.navigate(Destination.Licenses) { launchSingleTop = true } },
                    selectedSection = wideSection,
                )
            },
            detail = {
                when (wideSection) {
                    SettingsSection.Account -> AccountSettingsScreen(onBack = {}, showBack = false)
                    SettingsSection.Appearance -> AppearanceSettingsScreen(onBack = {}, showBack = false)
                    SettingsSection.Privacy -> PrivacySettingsScreen(onBack = {}, showBack = false)
                    SettingsSection.Notifications -> NotificationSettingsScreen(onBack = {}, showBack = false)
                }
            },
        )
    } else {
        when (initialSection) {
            null -> SettingsScreen(
                onOpenAccount = { nav.navigate(Destination.AccountSettings) },
                onOpenAppearance = { nav.navigate(Destination.AppearanceSettings) },
                onOpenPrivacy = { nav.navigate(Destination.PrivacySettings) },
                onOpenNotifications = { nav.navigate(Destination.NotificationSettings) },
                onOpenLicenses = { nav.navigate(Destination.Licenses) { launchSingleTop = true } },
            )
            SettingsSection.Account -> AccountSettingsScreen(onBack = { nav.popBackStack() })
            SettingsSection.Appearance -> AppearanceSettingsScreen(onBack = { nav.popBackStack() })
            SettingsSection.Privacy -> PrivacySettingsScreen(onBack = { nav.popBackStack() })
            SettingsSection.Notifications -> NotificationSettingsScreen(onBack = { nav.popBackStack() })
        }
    }
}

@Composable
private fun LicensesLayout(
    nav: NavHostController,
    entry: NavBackStackEntry,
    selectedLibraryId: String?,
    detail: (@Composable (wide: Boolean) -> Unit)?,
) {
    // Share one ViewModel across Licenses and LicenseDetail within SettingsGraph so search query and scroll survive.
    val graphEntry = remember(entry) { nav.getBackStackEntry<Destination.SettingsGraph>() }
    val licenses: LicensesViewModel = hiltViewModel(graphEntry)
    val ui by licenses.state.collectAsStateWithLifecycle()
    val widthDp = LocalConfiguration.current.screenWidthDp
    val wide = widthDp >= WideMinWidthDp
    var wideSelectedId by rememberSaveable(selectedLibraryId) { mutableStateOf(selectedLibraryId) }
    val activeId = wideSelectedId ?: ui.libraries.firstOrNull()?.id

    if (wide) {
        val actions = remember(licenses, nav) {
            LicensesActions(
                onBack = { nav.popBackStack<Destination.Licenses>(inclusive = true) },
                onQueryChange = licenses::setQuery,
                onOpenLibrary = { id -> wideSelectedId = id },
            )
        }
        val activeLibrary = activeId?.let(licenses::libraryById)
        TwoPane(
            listWidth = listPaneWidth(widthDp),
            list = { LicensesContent(ui, actions, selectedLibraryId = activeId) },
            detail = {
                LicenseDetailContent(
                    ui = LicenseDetailUiState(library = activeLibrary, loading = ui.loading),
                    onBack = {},
                    showBack = false,
                )
            },
        )
    } else if (detail == null) {
        LicensesScreen(
            onBack = { nav.popBackStack<Destination.Licenses>(inclusive = true) },
            onOpenLibrary = { id -> nav.navigate(Destination.LicenseDetail(id)) },
            viewModel = licenses,
        )
    } else {
        detail(false)
    }
}

// ---------------------------------------------------------------------------------------------
// Login state -> destination
// ---------------------------------------------------------------------------------------------

private fun googleAllowed(step: AuthStep): Boolean =
    (step as? AuthStep.EnterEmail)?.allowGoogle == true || (step as? AuthStep.EnterEmailCode)?.allowGoogle == true

/** The destination for a login step, or null when none applies (still loading). */
private fun AuthStep.destination(): Destination? = when (this) {
    AuthStep.EnterPhone -> Destination.Phone
    is AuthStep.ConfirmOnOtherDevice -> Destination.Qr
    is AuthStep.EnterCode -> Destination.Code
    is AuthStep.EnterEmail -> Destination.Email
    is AuthStep.EnterEmailCode -> Destination.EmailCode
    is AuthStep.EnterPassword -> Destination.Password
    AuthStep.Register -> Destination.Register
    is AuthStep.PremiumRequired, AuthStep.LoggedOut, is AuthStep.Failed -> Destination.Status
    AuthStep.LoggedIn -> Destination.MainGraph
    AuthStep.Loading -> null
}

/** Moves to [target], clearing the graph being left so system Back can't return to it. */
private fun NavHostController.goTo(target: Destination) {
    val current = currentDestination
    if (current?.hasRoute(target::class) == true) return
    when {
        target == Destination.MainGraph ->
            navigate(Destination.MainGraph) { popUpTo<Destination.AuthGraph> { inclusive = true }; launchSingleTop = true }
        // Signed out (or logged out) while in the main graph: leave it for the login screen.
        current?.isMain() == true ->
            navigate(target) { popUpTo<Destination.MainGraph> { inclusive = true }; launchSingleTop = true }
        // Back to the phone screen: pop to it if it is on the stack, so Back never stacks logins.
        target == Destination.Phone ->
            if (!popBackStack<Destination.Phone>(inclusive = false)) {
                navigate(target) { popUpTo(graph.findStartDestination().id) { inclusive = true } }
            }
        else -> navigate(target) { launchSingleTop = true }
    }
}

private fun NavDestination.isMain() = hierarchy.any { it.hasRoute<Destination.MainGraph>() }

private fun NavDestination.isTopLevelTab() =
    hasRoute<Destination.Chats>() || hasRoute<Destination.Contacts>() || hasRoute<Destination.Settings>() || hasRoute<Destination.MyProfile>()

// ---------------------------------------------------------------------------------------------
// Motion: the single place that decides how any screen moves
// ---------------------------------------------------------------------------------------------

private enum class Move { Stack, Fade, None }

private class Motion(
    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
)

// Material "shared axis" (X), as in Google's own apps: 300 ms; the outgoing screen fades out over the first
// 90 ms, the incoming one fades in over the remaining 210 ms, and both travel 30 dp along the x axis.
private const val TotalMillis = 300
private const val OutMillis = 90
private const val InMillis = TotalMillis - OutMillis
private val Travel = 30.dp
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val fadeInSpec = fadeIn(tween(InMillis, delayMillis = OutMillis, easing = LinearEasing))
private val fadeOutSpec = fadeOut(tween(OutMillis, easing = LinearEasing))

/**
 * Which kind of movement applies between two screens:
 *  - across graphs (sign in / sign out): cross-fade
 *  - inside the main graph on a wide window: none, the list pane stays put and only the detail changes
 *  - otherwise: shared-axis slide
 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.move(wide: Boolean): Move {
    val from = initialState.destination.isMain()
    val to = targetState.destination.isMain()
    val switchingTabs = initialState.destination.isTopLevelTab() && targetState.destination.isTopLevelTab()
    return when {
        from != to -> Move.Fade
        to && wide -> Move.None
        switchingTabs -> Move.Fade
        else -> Move.Stack
    }
}

/** [wide] is read when a transition starts, so resizing the window never rebuilds the NavHost. */
@Composable
private fun rememberMotion(wide: State<Boolean>): Motion {
    val travelPx = with(LocalDensity.current) { Travel.roundToPx() }
    return remember(travelPx) { buildMotion(wide, travelPx) }
}

private fun buildMotion(wide: State<Boolean>, travelPx: Int): Motion {
    fun slideIn(dir: Int) = slideInHorizontally(tween(TotalMillis, easing = Emphasized)) { dir * travelPx }
    fun slideOut(dir: Int) = slideOutHorizontally(tween(TotalMillis, easing = Emphasized)) { dir * travelPx }
    return Motion(
        enter = { when (move(wide.value)) { Move.Stack -> fadeInSpec + slideIn(+1); Move.Fade -> fadeInSpec; Move.None -> EnterTransition.None } },
        exit = { when (move(wide.value)) { Move.Stack -> fadeOutSpec + slideOut(-1); Move.Fade -> fadeOutSpec; Move.None -> ExitTransition.None } },
        popEnter = { when (move(wide.value)) { Move.Stack -> fadeInSpec + slideIn(-1); Move.Fade -> fadeInSpec; Move.None -> EnterTransition.None } },
        popExit = { when (move(wide.value)) { Move.Stack -> fadeOutSpec + slideOut(+1); Move.Fade -> fadeOutSpec; Move.None -> ExitTransition.None } },
    )
}
