package com.reelhome.app.analytics

import android.app.Application
import android.util.Log
import com.facebook.FacebookSdk
import com.facebook.appevents.AppEventsLogger
import com.reelhome.app.BuildConfig

internal object MetaSink {
    private var logger: AppEventsLogger? = null

    // Automatic SDK event logging stays off. The consent gate owns activation
    // and sends the allowlisted app event once per process.
    @Suppress("DEPRECATION")
    fun send(app: Application, action: Action) {
        if (!Campaign.available) return
        runCatching {
            val events = logger ?: run {
                FacebookSdk.setApplicationId(BuildConfig.META_APP_ID)
                FacebookSdk.setClientToken(BuildConfig.META_CLIENT_TOKEN)
                FacebookSdk.sdkInitialize(app)
                FacebookSdk.fullyInitialize()
                FacebookSdk.setAdvertiserIDCollectionEnabled(true)
                AppEventsLogger.activateApp(app)
                AppEventsLogger.newLogger(app).also { logger = it }
            }
            events.logEvent(action.event)
            if (action == Action.OPEN || action == Action.LAUNCHER_ACTIVATED) events.flush()
        }.onFailure { Log.w("Campaign", "Measurement unavailable") }
    }

    fun stop() {
        logger = null
        if (FacebookSdk.isInitialized()) runCatching { FacebookSdk.setAdvertiserIDCollectionEnabled(false) }
    }
}
