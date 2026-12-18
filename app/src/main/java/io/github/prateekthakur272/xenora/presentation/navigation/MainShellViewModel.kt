package io.github.prateekthakur272.xenora.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.usecase.ObserveChats
import io.github.prateekthakur272.xenora.domain.usecase.ObserveMyProfile
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** What the navigation bar and rail need: the signed-in user (for the avatar) and how many chats have unread messages. */
@HiltViewModel
class MainShellViewModel @Inject constructor(observeMe: ObserveMyProfile, observeChats: ObserveChats) : ViewModel() {
    val me: StateFlow<UserProfile?> = observeMe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Chats with unread messages, not counting muted ones, which Telegram doesn't badge either. */
    val unreadChats: StateFlow<Int> = observeChats()
        .map { chats -> chats.count { it.unreadCount > 0 && !it.isMuted } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
