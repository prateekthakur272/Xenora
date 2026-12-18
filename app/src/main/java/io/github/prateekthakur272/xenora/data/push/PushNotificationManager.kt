package io.github.prateekthakur272.xenora.data.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.prateekthakur272.xenora.MainActivity
import io.github.prateekthakur272.xenora.R
import io.github.prateekthakur272.xenora.data.mapper.TdMapper
import io.github.prateekthakur272.xenora.data.telegram.AuthState
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import io.github.prateekthakur272.xenora.di.ApplicationScope
import io.github.prateekthakur272.xenora.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

/** Creates Android notification channels and renders TDLib / fallback FCM push notifications. */
@Singleton
class PushNotificationManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val client: TelegramClient,
    private val mapper: TdMapper,
    private val settings: SettingsRepository,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val manager by lazy { NotificationManagerCompat.from(context) }

    fun start() {
        createChannels()
        scope.launch {
            client.authState
                .map { it is AuthState.Ready }
                .distinctUntilChanged()
                .collect { ready ->
                    if (ready) {
                        // TDLib keeps UpdateNotification / UpdateNotificationGroup disabled until these options are > 0.
                        client.send(TdApi.SetOption("notification_group_count_max", TdApi.OptionValueInteger(5)))
                        client.send(TdApi.SetOption("notification_group_size_max", TdApi.OptionValueInteger(10)))
                    }
                }
        }
        scope.launch {
            client.updates.collect { update ->
                when (update) {
                    is TdApi.UpdateNotificationGroup -> onGroupUpdate(update)
                    is TdApi.UpdateNotification -> onSingleUpdate(update)
                    else -> Unit
                }
            }
        }
    }

    fun showFallbackNotification(title: String, body: String) {
        if (!canNotify()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title.ifBlank { context.getString(R.string.app_name) })
            .setContentText(body.ifBlank { "New message" })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        notifySafely(FALLBACK_NOTIFICATION_ID, notification)
    }

    /** Posts a notification unless the user has not granted (or has revoked) the notification permission. */
    private fun notifySafely(id: Int, notification: android.app.Notification) {
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // Permission denied: nothing to show.
        }
    }

    private fun createChannels() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(CHANNEL_MESSAGES, "Messages", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_GROUPS, "Groups", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_CHANNELS, "Channels", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_CALLS, "Calls", NotificationManager.IMPORTANCE_HIGH),
        )
        nm.createNotificationChannels(channels)
    }

    private fun onGroupUpdate(update: TdApi.UpdateNotificationGroup) {
        update.removedNotificationIds.forEach { id -> manager.cancel(id) }
        if (update.addedNotifications.isEmpty() || !canNotify()) return

        val chat = client.store.chat(update.chatId)
        val title = chat?.title?.ifBlank { null } ?: context.getString(R.string.app_name)
        val channelId = channelForChat(chat, update.type)

        update.addedNotifications.forEach { n ->
            postNotification(n, update.chatId, title, channelId)
        }
    }

    private fun onSingleUpdate(update: TdApi.UpdateNotification) {
        if (!canNotify()) return
        val n = update.notification
        val chatId = (n.type as? TdApi.NotificationTypeNewMessage)?.message?.chatId ?: 0L
        val title = if (chatId != 0L) {
            client.store.chat(chatId)?.title?.ifBlank { null } ?: context.getString(R.string.app_name)
        } else {
            context.getString(R.string.app_name)
        }
        val channelId = channelForChat(client.store.chat(chatId), null)
        postNotification(n, chatId, title, channelId)
    }

    private fun postNotification(
        notification: TdApi.Notification,
        chatId: Long,
        chatTitle: String,
        channelId: String,
    ) {
        val appPrefs = settings.settings.value
        val (contentTitle, contentText, targetChannel) = when (val t = notification.type) {
            is TdApi.NotificationTypeNewMessage -> {
                val preview = if (t.showPreview) mapper.preview(t.message.content) else "New message"
                val sender = senderPrefix(t.message, chatTitle)
                Triple(chatTitle, if (sender != null) "$sender: $preview" else preview, channelId)
            }
            is TdApi.NotificationTypeNewCall -> {
                if (!appPrefs.callNotifications) return
                Triple(chatTitle, "Incoming call", CHANNEL_CALLS)
            }
            else -> Triple(chatTitle, "New notification", channelId)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (chatId != 0L) putExtra(EXTRA_CHAT_ID, chatId)
        }
        val pending = PendingIntent.getActivity(
            context,
            notification.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, targetChannel)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setWhen(notification.date * 1000L)
            .setSilent(notification.isSilent)
            .setAutoCancel(true)
            .setContentIntent(pending)

        notifySafely(notification.id, builder.build())
    }

    private fun senderPrefix(message: TdApi.Message, chatTitle: String): String? {
        val sender = when (val s = message.senderId) {
            is TdApi.MessageSenderUser -> client.store.user(s.userId)?.let { u ->
                listOf(u.firstName, u.lastName).filter { it.isNotBlank() }.joinToString(" ")
            }
            is TdApi.MessageSenderChat -> client.store.chat(s.chatId)?.title
            else -> null
        }?.takeIf { it.isNotBlank() }
        return sender?.takeIf { it != chatTitle }
    }

    private fun channelForChat(chat: TdApi.Chat?, type: TdApi.NotificationGroupType?): String {
        if (type is TdApi.NotificationGroupTypeCalls) return CHANNEL_CALLS
        return when (val t = chat?.type) {
            is TdApi.ChatTypeBasicGroup -> CHANNEL_GROUPS
            is TdApi.ChatTypeSupergroup -> if (t.isChannel) CHANNEL_CHANNELS else CHANNEL_GROUPS
            else -> CHANNEL_MESSAGES
        }
    }

    private fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    companion object {
        const val CHANNEL_MESSAGES = "xenora_messages"
        const val CHANNEL_GROUPS = "xenora_groups"
        const val CHANNEL_CHANNELS = "xenora_channels"
        const val CHANNEL_CALLS = "xenora_calls"
        const val EXTRA_CHAT_ID = "extra_chat_id"
        private const val FALLBACK_NOTIFICATION_ID = 9001
    }
}
