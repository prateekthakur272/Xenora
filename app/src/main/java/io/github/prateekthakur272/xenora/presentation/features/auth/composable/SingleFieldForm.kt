package io.github.prateekthakur272.xenora.presentation.features.auth.composable

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout

/** One text field and a Continue button: the shared body of the email, email-code and password screens. */
@Composable
internal fun SingleFieldForm(
    illustration: Illustration,
    title: String,
    subtitle: String,
    label: String,
    keyboard: KeyboardType,
    busy: Boolean,
    error: String?,
    action: String,
    onSubmit: (String) -> Unit,
    secret: Boolean = false,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    var value by rememberSaveable(label) { mutableStateOf("") }
    var shown by rememberSaveable(label) { mutableStateOf(false) }
    val submit = { if (value.isNotBlank() && !busy) onSubmit(value) }
    LoginScreenLayout(illustration, title, subtitle, error) {
        OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            label = { Text(label) },
            singleLine = true,
            enabled = !busy,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            visualTransformation = if (secret && !shown) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = if (secret) ({ TextButton(onClick = { shown = !shown }) { Text(if (shown) "Hide" else "Show") } }) else null,
            modifier = Modifier.fillMaxWidth(),
        )
        PrimaryButton(action, busy, submit, enabled = value.isNotBlank())
        extra()
    }
}
