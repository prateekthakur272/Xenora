package io.github.prateekthakur272.xenora.data.telegram

import io.github.prateekthakur272.xenora.domain.model.CodeDelivery
import android.content.Context
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.prateekthakur272.xenora.BuildConfig
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thin wrapper around TDLib's [Client]. TDLib does networking, storage and encryption.
 *
 * Every update flows through [store] first (so cached state is current by the time anyone
 * reacts), then out on [updates]. Login progress is on [authState].
 */
@Singleton
class TelegramClient @Inject constructor(
    @ApplicationContext context: Context,
    val store: TelegramStore,
) {
    private val appContext = context.applicationContext

    private val _authState = MutableStateFlow<AuthState>(AuthState.Initializing)
    val authState: StateFlow<AuthState> = _authState

    private val _updates = MutableSharedFlow<TdApi.Update>(
        extraBufferCapacity = 2048,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    /** Every raw TDLib update (including those the store ignores). */
    val updates: SharedFlow<TdApi.Update> = _updates.asSharedFlow()

    @Volatile
    private var client: Client = createClient()

    private fun createClient(): Client = Client.create(
        { obj ->
            if (obj is TdApi.Update) {
                if (obj is TdApi.UpdateAuthorizationState) onAuthState(obj.authorizationState)
                store.handle(obj)
                _updates.tryEmit(obj)
            }
        },
        { e -> _authState.value = AuthState.Error(e.message ?: "TDLib update handler failed") },
        { e -> _authState.value = AuthState.Error(e.message ?: "TDLib client failed") },
    )

    fun send(query: TdApi.Function<*>, onResult: (TdApi.Object) -> Unit = {}) {
        client.send(query) { result -> onResult(result) }
    }

    /** Tells TDLib whether the app is actively in the foreground so push notifications behave properly. */
    fun setOnline(online: Boolean) {
        if (_authState.value !is AuthState.Ready) return
        send(TdApi.SetOption("online", TdApi.OptionValueBoolean(online)))
    }

    /** Starts a fresh TDLib instance after [AuthState.Closed] (i.e. after log out). */
    fun restart() {
        store.clear()
        _authState.value = AuthState.Initializing
        client = createClient()
    }

    private fun onAuthState(state: TdApi.AuthorizationState) {
        _authState.value = when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                send(tdlibParameters())
                AuthState.Initializing
            }
            is TdApi.AuthorizationStateWaitPhoneNumber -> AuthState.WaitPhone
            is TdApi.AuthorizationStateWaitEmailAddress ->
                AuthState.WaitEmailAddress(state.allowAppleId, state.allowGoogleId)
            is TdApi.AuthorizationStateWaitEmailCode ->
                AuthState.WaitEmailCode(state.allowAppleId, state.allowGoogleId)
            is TdApi.AuthorizationStateWaitCode ->
                AuthState.WaitCode(
                    state.codeInfo.phoneNumber,
                    state.codeInfo.timeout,
                    codeLength(state.codeInfo.type),
                    delivery(state.codeInfo.type) ?: CodeDelivery.Other,
                    delivery(state.codeInfo.nextType),
                )
            is TdApi.AuthorizationStateWaitOtherDeviceConfirmation ->
                AuthState.WaitOtherDeviceConfirmation(state.link)
            is TdApi.AuthorizationStateWaitRegistration ->
                AuthState.WaitRegistration(state.termsOfService?.text?.text.orEmpty())
            is TdApi.AuthorizationStateWaitPassword ->
                AuthState.WaitPassword(state.passwordHint, state.recoveryEmailAddressPattern.ifEmpty { null })
            is TdApi.AuthorizationStateWaitPremiumPurchase ->
                AuthState.WaitPremiumPurchase(state.supportEmailAddress, state.premiumDayCount)
            is TdApi.AuthorizationStateReady -> AuthState.Ready
            is TdApi.AuthorizationStateLoggingOut -> AuthState.LoggingOut
            is TdApi.AuthorizationStateClosing -> AuthState.LoggingOut
            is TdApi.AuthorizationStateClosed -> AuthState.Closed
            else -> AuthState.Error("Unsupported login step: ${state.javaClass.simpleName}")
        }
    }

    private fun tdlibParameters() = TdApi.SetTdlibParameters(
        /* useTestDc */ false,
        /* databaseDirectory */ File(appContext.filesDir, "tdlib").absolutePath,
        /* filesDirectory */ File(appContext.filesDir, "tdlib_files").absolutePath,
        /* databaseEncryptionKey */ ByteArray(0),
        /* useFileDatabase */ true,
        /* useChatInfoDatabase */ true,
        /* useMessageDatabase */ true,
        /* useSecretChats */ true,
        BuildConfig.TELEGRAM_API_ID,
        BuildConfig.TELEGRAM_API_HASH,
        Locale.getDefault().language.ifEmpty { "en" },
        Build.MODEL,
        Build.VERSION.RELEASE,
        BuildConfig.VERSION_NAME,
    )

    private fun delivery(type: TdApi.AuthenticationCodeType?): CodeDelivery? = when (type) {
        null -> null
        is TdApi.AuthenticationCodeTypeSms, is TdApi.AuthenticationCodeTypeSmsWord,
        is TdApi.AuthenticationCodeTypeSmsPhrase -> CodeDelivery.Sms
        is TdApi.AuthenticationCodeTypeCall, is TdApi.AuthenticationCodeTypeFlashCall,
        is TdApi.AuthenticationCodeTypeMissedCall -> CodeDelivery.Call
        is TdApi.AuthenticationCodeTypeTelegramMessage -> CodeDelivery.TelegramApp
        else -> CodeDelivery.Other
    }

    /** Digits expected in the login code; 5 when TDLib does not say. */
    private fun codeLength(type: TdApi.AuthenticationCodeType?): Int = when (type) {
        is TdApi.AuthenticationCodeTypeTelegramMessage -> type.length
        is TdApi.AuthenticationCodeTypeSms -> type.length
        is TdApi.AuthenticationCodeTypeCall -> type.length
        is TdApi.AuthenticationCodeTypeMissedCall -> type.length
        is TdApi.AuthenticationCodeTypeFragment -> type.length
        is TdApi.AuthenticationCodeTypeFirebaseAndroid -> type.length
        is TdApi.AuthenticationCodeTypeFirebaseIos -> type.length
        else -> 0
    }.takeIf { it in 4..8 } ?: 5
}
