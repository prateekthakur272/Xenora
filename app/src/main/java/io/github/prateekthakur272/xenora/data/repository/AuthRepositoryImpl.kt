package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.telegram.AuthState
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.domain.model.AuthStep
import io.github.prateekthakur272.xenora.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(private val client: TelegramClient) : AuthRepository {

    override val step: Flow<AuthStep> = client.authState.map { it.toStep() }.distinctUntilChanged()

    override suspend fun submitPhone(phone: String) { client.request(TdApi.SetAuthenticationPhoneNumber(phone, null)) }
    override suspend fun submitCode(code: String) { client.request(TdApi.CheckAuthenticationCode(code)) }
    override suspend fun submitEmail(email: String) { client.request(TdApi.SetAuthenticationEmailAddress(email)) }
    override suspend fun submitEmailCode(code: String) {
        client.request(TdApi.CheckAuthenticationEmailCode(TdApi.EmailAddressAuthenticationCode(code)))
    }
    override suspend fun submitGoogleToken(token: String) {
        client.request(TdApi.CheckAuthenticationEmailCode(TdApi.EmailAddressAuthenticationGoogleId(token)))
    }
    override suspend fun submitPassword(password: String) { client.request(TdApi.CheckAuthenticationPassword(password)) }
    override suspend fun register(firstName: String, lastName: String) {
        client.request(TdApi.RegisterUser(firstName, lastName, false))
    }
    override suspend fun resendCode() { client.request(TdApi.ResendAuthenticationCode(null)) }
    override suspend fun requestQrLogin() { client.request(TdApi.RequestQrCodeAuthentication(LongArray(0))) }
    override suspend fun cancelLogin() {
        // TDLib persists the login step, so recreating the client alone would land on the same step again.
        // Logging out discards that partial login; once the instance closes, start a fresh one.
        client.request(TdApi.LogOut())
        client.authState.first { it is AuthState.Closed }
        client.restart()
    }
    override suspend fun logOut() { client.request(TdApi.LogOut()) }
    override fun restart() = client.restart()

    private fun AuthState.toStep(): AuthStep = when (this) {
        AuthState.Initializing -> AuthStep.Loading
        AuthState.WaitPhone -> AuthStep.EnterPhone
        is AuthState.WaitEmailAddress -> AuthStep.EnterEmail(allowGoogle)
        is AuthState.WaitEmailCode -> AuthStep.EnterEmailCode(allowGoogle)
        is AuthState.WaitCode -> AuthStep.EnterCode(phoneNumber, codeLength, timeoutSeconds.takeIf { it > 0 } ?: 60, delivery, nextDelivery)
        is AuthState.WaitOtherDeviceConfirmation -> AuthStep.ConfirmOnOtherDevice(link)
        is AuthState.WaitRegistration -> AuthStep.Register
        is AuthState.WaitPassword -> AuthStep.EnterPassword(hint)
        is AuthState.WaitPremiumPurchase -> AuthStep.PremiumRequired(supportEmail)
        AuthState.Ready -> AuthStep.LoggedIn
        AuthState.LoggingOut -> AuthStep.Loading
        AuthState.Closed -> AuthStep.LoggedOut
        is AuthState.Error -> AuthStep.Failed(message)
    }
}
