package io.github.prateekthakur272.xenora.data.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import io.github.prateekthakur272.xenora.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Receives FCM token refreshes and Telegram encrypted push payloads. */
@AndroidEntryPoint
class XenoraFirebaseMessagingService : FirebaseMessagingService() {
    @Inject lateinit var registrar: PushTokenRegistrar
    @Inject lateinit var notifications: PushNotificationManager
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    override fun onNewToken(token: String) {
        appScope.launch { registrar.registerToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (message.data.isNotEmpty()) {
            appScope.launch { registrar.processRemotePayload(message.data) }
        } else {
            message.notification?.let { notif ->
                notifications.showFallbackNotification(
                    title = notif.title.orEmpty(),
                    body = notif.body.orEmpty(),
                )
            }
        }
    }
}
