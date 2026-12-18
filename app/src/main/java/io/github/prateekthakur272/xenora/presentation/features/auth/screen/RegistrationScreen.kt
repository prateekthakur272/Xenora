package io.github.prateekthakur272.xenora.presentation.features.auth.screen

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.PrimaryButton
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout

@Composable
internal fun RegistrationScreen(busy: Boolean, error: String?, onSubmit: (String, String) -> Unit) {
    var first by rememberSaveable { mutableStateOf("") }
    var last by rememberSaveable { mutableStateOf("") }
    LoginScreenLayout(Illustration.Register, "Create your profile", "Add your name so friends can recognise you.", error) {
        OutlinedTextField(
            first, { first = it }, label = { Text("First name") }, singleLine = true, enabled = !busy,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        OutlinedTextField(
            last, { last = it }, label = { Text("Last name (optional)") }, singleLine = true, enabled = !busy,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (first.isNotBlank() && !busy) onSubmit(first, last) }),
        )
        PrimaryButton("Sign up", busy, { onSubmit(first, last) }, enabled = first.isNotBlank())
    }
}
