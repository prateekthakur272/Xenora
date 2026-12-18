package io.github.prateekthakur272.xenora.domain.model

/** Login progress, independent of TDLib. */
/** How Telegram delivers (or would deliver, on resend) the login code. */
enum class CodeDelivery { Sms, Call, TelegramApp, Other }

sealed interface AuthStep {
    data object Loading : AuthStep
    data object EnterPhone : AuthStep
    data class EnterCode(
        val phoneNumber: String,
        val codeLength: Int = 5,
        val resendSeconds: Int = 60,
        /** How the code that is on its way was sent. */
        val delivery: CodeDelivery = CodeDelivery.Other,
        /** How a resend will be sent, or null when Telegram has no other way to offer. */
        val nextDelivery: CodeDelivery? = null,
    ) : AuthStep
    data class EnterEmail(val allowGoogle: Boolean = false) : AuthStep
    data class EnterEmailCode(val allowGoogle: Boolean = false) : AuthStep
    data class EnterPassword(val hint: String) : AuthStep
    data class ConfirmOnOtherDevice(val link: String) : AuthStep
    data object Register : AuthStep
    data class PremiumRequired(val supportEmail: String) : AuthStep
    data object LoggedIn : AuthStep
    data object LoggedOut : AuthStep
    data class Failed(val message: String) : AuthStep
}

/** Failure shown to the user. Data-layer errors are converted to this. */
open class AppException(message: String, cause: Throwable? = null) : Exception(message, cause)
