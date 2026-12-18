package io.github.prateekthakur272.xenora.data.telegram

import io.github.prateekthakur272.xenora.domain.model.CodeDelivery

/** Where the user is in the login flow. Mirrors every TDLib `AuthorizationState*`. */
sealed interface AuthState {
    data object Initializing : AuthState
    data object WaitPhone : AuthState
    data class WaitEmailAddress(val allowApple: Boolean, val allowGoogle: Boolean) : AuthState
    data class WaitEmailCode(val allowApple: Boolean, val allowGoogle: Boolean) : AuthState
    data class WaitCode(
        val phoneNumber: String,
        val timeoutSeconds: Int,
        val codeLength: Int = 5,
        val delivery: CodeDelivery = CodeDelivery.Other,
        val nextDelivery: CodeDelivery? = null,
    ) : AuthState
    /** Show [link] as a QR code; the user confirms from an already logged-in device. */
    data class WaitOtherDeviceConfirmation(val link: String) : AuthState
    data class WaitRegistration(val termsText: String) : AuthState
    data class WaitPassword(val hint: String, val recoveryEmailPattern: String?) : AuthState
    data class WaitPremiumPurchase(val supportEmail: String, val premiumDays: Int) : AuthState
    data object Ready : AuthState
    data object LoggingOut : AuthState
    /** TDLib instance is dead (after log out). Call [TelegramClient.restart]. */
    data object Closed : AuthState
    data class Error(val message: String) : AuthState
}
