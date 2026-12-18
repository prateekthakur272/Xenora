package io.github.prateekthakur272.xenora.data.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.prateekthakur272.xenora.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Safe wrapper over Firebase Analytics and Crashlytics.
 * All calls become no-ops until `app/google-services.json` is present and Firebase initializes.
 */
@Singleton
class FirebaseTelemetry @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun isConfigured(): Boolean =
        FirebaseApp.getApps(context).isNotEmpty() ||
            runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)

    fun initialize() {
        if (!isConfigured()) return
        runCatching {
            FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
            FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(!BuildConfig.DEBUG)
        }
    }

    fun logEvent(name: String, params: Bundle? = null) {
        if (!isConfigured()) return
        runCatching { FirebaseAnalytics.getInstance(context).logEvent(name, params) }
    }

    fun recordNonFatal(throwable: Throwable) {
        if (!isConfigured()) return
        runCatching { FirebaseCrashlytics.getInstance().recordException(throwable) }
    }
}
