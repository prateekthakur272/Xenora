package io.github.prateekthakur272.xenora.presentation.features.auth.screen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.CountryPicker
import io.github.prateekthakur272.xenora.presentation.features.auth.composable.PrimaryButton
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout
import io.github.prateekthakur272.xenora.presentation.features.auth.viewmodel.CountryViewModel

@Composable
internal fun PhoneLoginScreen(
    busy: Boolean,
    error: String?,
    onSubmit: (String) -> Unit,
    onQr: () -> Unit,
    countries: CountryViewModel = hiltViewModel(),
) {
    val initial = countries.deviceCountry
    var iso by rememberSaveable { mutableStateOf(initial.iso) }
    var code by rememberSaveable { mutableStateOf(initial.dialCode) }
    var number by rememberSaveable { mutableStateOf("") }
    var picking by rememberSaveable { mutableStateOf(false) }

    // The country follows the typed dial code; keep the chosen one when it still matches.
    val country = countries.forDialCode(code, preferIso = iso)
    val valid = code.isNotEmpty() && number.length >= 5
    val submit = { if (valid && !busy) onSubmit("+$code$number") }

    LoginScreenLayout(
        Illustration.Welcome, "Your phone number",
        "Choose your country and enter your number. We'll send you a confirmation code.", error,
    ) {
        Surface(
            onClick = { picking = true },
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(country?.flag ?: "🌐", fontSize = 24.sp)
                Spacer(Modifier.width(12.dp))
                Text(
                    country?.name ?: "Choose a country",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                Icon(AppIcons.DropDown, contentDescription = "Choose country")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(4) },
                label = { Text("Code") },
                prefix = { Text("+") },
                singleLine = true,
                enabled = !busy,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier.width(96.dp),
            )
            OutlinedTextField(
                value = number,
                onValueChange = { number = it.filter(Char::isDigit).take(15) },
                label = { Text("Phone number") },
                singleLine = true,
                enabled = !busy,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f),
            )
        }
        PrimaryButton("Continue", busy, submit, enabled = valid)
        TextButton(onClick = onQr, enabled = !busy) { Text("Log in with QR code") }
    }

    if (picking) {
        CountryPicker(
            viewModel = countries,
            selectedIso = country?.iso,
            suggested = initial,
            onPick = { iso = it.iso; code = it.dialCode; picking = false },
            onDismiss = { picking = false },
        )
    }
}
