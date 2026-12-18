package io.github.prateekthakur272.xenora

import android.app.Activity
import android.app.Application
import android.os.Bundle
import dagger.hilt.android.HiltAndroidApp
import io.github.prateekthakur272.xenora.data.analytics.FirebaseTelemetry
import io.github.prateekthakur272.xenora.data.push.PushNotificationManager
import io.github.prateekthakur272.xenora.data.push.PushTokenRegistrar
import io.github.prateekthakur272.xenora.data.telegram.TelegramClient
import javax.inject.Inject

@HiltAndroidApp
class XenoraApp : Application() {
    @Inject lateinit var telemetry: FirebaseTelemetry
    @Inject lateinit var pushNotificationManager: PushNotificationManager
    @Inject lateinit var pushTokenRegistrar: PushTokenRegistrar
    @Inject lateinit var telegramClient: TelegramClient

    private var startedActivities = 0

    override fun onCreate() {
        super.onCreate()
        telemetry.initialize()
        pushNotificationManager.start()
        pushTokenRegistrar.start()

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                if (startedActivities++ == 0) telegramClient.setOnline(true)
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivities = (startedActivities - 1).coerceAtLeast(0)
                if (startedActivities == 0) telegramClient.setOnline(false)
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
