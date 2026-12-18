package io.github.prateekthakur272.xenora.presentation.features.auth.screen
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import io.github.prateekthakur272.xenora.domain.model.CodeDelivery
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.domain.model.AuthStep
import io.github.prateekthakur272.xenora.presentation.common.AppLoader
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout
import kotlinx.coroutines.delay

@Composable
internal fun VerificationCodeScreen(
    step: AuthStep.EnterCode,
    busy: Boolean,
    error: String?,
    onSubmit: (String) -> Unit,
    onResend: () -> Unit,
    onWrongNumber: () -> Unit,
) {
    // A resend arrives as a new step (new delivery method, new timeout), which restarts the countdown.
    var secondsLeft by rememberSaveable(step.delivery, step.nextDelivery) { mutableIntStateOf(step.resendSeconds) }
    LaunchedEffect(secondsLeft) {
        if (secondsLeft > 0) { delay(1_000); secondsLeft-- }
    }
    val number = step.phoneNumber.let { if (it.startsWith("+")) it else "+$it" }
    LoginScreenLayout(
        Illustration.EnterCode, "Enter the code",
        when (step.delivery) {
            CodeDelivery.Sms -> "We sent an SMS with your code to $number."
            CodeDelivery.Call -> "Telegram is calling $number. Answer and listen for the code."
            CodeDelivery.TelegramApp -> "We sent a code to your Telegram app on another device. Look for a chat from Telegram."
            CodeDelivery.Other -> "We sent a code to $number. Check your Telegram app or messages."
        },
        error,
    ) {
        CodeBoxes(step.codeLength, busy, error, onSubmit)
        if (busy) AppLoader(size = 24.dp, strokeWidth = 2.2.dp)
        ResendSection(step.nextDelivery, secondsLeft, busy) { onResend(); secondsLeft = step.resendSeconds }
        TextButton(onClick = onWrongNumber, enabled = !busy) { Text("Wrong number?") }
    }
}

/** "Didn't get the code?" with a button that names exactly how the next code will be sent. */
@Composable
private fun ResendSection(next: CodeDelivery?, secondsLeft: Int, busy: Boolean, onResend: () -> Unit) {
    Text("Didn't get the code?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (next == null) {
        Text(
            "Telegram has no other way to send it right now. Check the number, wait a while, or try again later.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        return
    }
    val (action, countdown) = when (next) {
        CodeDelivery.Sms -> "Send code by SMS" to "SMS"
        CodeDelivery.Call -> "Call me with the code" to "a phone call"
        CodeDelivery.TelegramApp -> "Send code to my Telegram app" to "a message in your Telegram app"
        CodeDelivery.Other -> "Resend code" to "a new code"
    }
    OutlinedButton(
        onClick = onResend,
        enabled = !busy && secondsLeft == 0,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) { Text(action) }
    if (secondsLeft > 0) {
        Text(
            "You can request $countdown in %d:%02d".format(secondsLeft / 60, secondsLeft % 60),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CodeBoxes(length: Int, busy: Boolean, error: String?, onComplete: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // After a rejected code, clear the boxes and put the cursor back.
    LaunchedEffect(busy, error) {
        if (!busy && error != null) { value = ""; focus.requestFocus() }
    }
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = { raw ->
            val digits = raw.filter(Char::isDigit).take(length)
            value = digits
            if (digits.length == length) onComplete(digits)
        },
        enabled = !busy,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        cursorBrush = SolidColor(Color.Transparent),
        textStyle = MaterialTheme.typography.headlineSmall.copy(color = Color.Transparent),
        modifier = Modifier.focusRequester(focus),
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                repeat(length) { i ->
                    val active = i == value.length && !busy
                    val border = when {
                        error != null && value.isEmpty() -> colors.error
                        active -> colors.primary
                        else -> Color.Transparent
                    }
                    Box(
                        Modifier.weight(1f, fill = false).widthIn(max = 52.dp).aspectRatio(0.8f)
                            .clip(MaterialTheme.shapes.small)
                            .background(colors.surfaceVariant.copy(alpha = 0.6f))
                            .border(2.dp, border, MaterialTheme.shapes.small)
                            .clickable(enabled = !busy) { focus.requestFocus() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(value.getOrNull(i)?.toString().orEmpty(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    )
}
