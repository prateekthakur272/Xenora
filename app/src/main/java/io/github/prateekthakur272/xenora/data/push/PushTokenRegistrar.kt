package io.github.prateekthakur272.xenora.data.push

import com.google.firebase.messaging.FirebaseMessaging
import io.github.prateekthakur272.xenora.data.analytics.FirebaseTelemetry
import io.github.prateekthakur272.xenora.data.telegram.AuthState
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.data.telegram.request
import io.github.prateekthakur272.xenora.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.TdApi
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** Registers the FCM device token with TDLib once signed in and forwards incoming push payloads. */
@Singleton
class PushTokenRegistrar @Inject constructor(
    private val client: TelegramClient,
    private val telemetry: FirebaseTelemetry,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            client.authState
                .map { it is AuthState.Ready }
                .distinctUntilChanged()
                .collect { ready ->
                    if (ready) syncCurrentToken()
                }
        }
    }

    suspend fun syncCurrentToken() {
        if (!telemetry.isConfigured()) return
        val token = fetchFcmToken() ?: return
        registerToken(token)
    }

    suspend fun registerToken(token: String) {
        if (token.isBlank() || client.authState.value !is AuthState.Ready) return
        runCatching {
            client.request(TdApi.RegisterDevice(TdApi.DeviceTokenFirebaseCloudMessaging(token, true), LongArray(0)))
        }.onFailure(telemetry::recordNonFatal)
    }

    suspend fun processRemotePayload(data: Map<String, String>) {
        if (data.isEmpty()) return
        val payload = serializePushPayload(data)
        runCatching {
            client.request(TdApi.ProcessPushNotification(payload))
        }.onFailure(telemetry::recordNonFatal)
    }

    private suspend fun fetchFcmToken(): String? = suspendCancellableCoroutine { cont ->
        runCatching {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token -> if (cont.isActive) cont.resume(token) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }
}

internal fun serializePushPayload(data: Map<String, String>): String =
    JSONObject().apply {
        data.forEach { (k, v) -> put(k, v) }
    }.toString()
