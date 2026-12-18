package io.github.prateekthakur272.xenora.presentation.features.auth.composable

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import io.github.prateekthakur272.xenora.BuildConfig
import kotlinx.coroutines.launch

/** Google sign-in needs an OAuth client id that Telegram accepts; without one the button stays hidden. */
internal val GoogleSignInConfigured: Boolean get() = BuildConfig.GOOGLE_AUTH_CLIENT_ID.isNotBlank()

/** Asks Google for an ID token; returns null if the person dismissed the sheet. */
private suspend fun requestGoogleIdToken(context: Context): String? {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_AUTH_CLIENT_ID).build())
        .build()
    val credential = try {
        CredentialManager.create(context).getCredential(context, request).credential
    } catch (_: GetCredentialCancellationException) {
        return null
    }
    if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }
    throw IllegalStateException("Unexpected credential type")
}

/** "Continue with Google" button that hands the resulting ID token to [onToken]. */
@Composable
internal fun GoogleSignInButton(busy: Boolean, onToken: (String) -> Unit, onFailure: (String) -> Unit) {
    if (!GoogleSignInConfigured) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    OutlinedButton(
        onClick = {
            scope.launch {
                try {
                    requestGoogleIdToken(context)?.let(onToken)
                } catch (_: GetCredentialException) {
                    onFailure("Google sign-in isn't available on this device.")
                } catch (_: IllegalStateException) {
                    onFailure("Google sign-in failed. Try again.")
                }
            }
        },
        enabled = !busy,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) { Text("Continue with Google") }
}
