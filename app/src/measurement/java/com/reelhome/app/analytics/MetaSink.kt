package com.reelhome.app.analytics

import android.app.Application
import android.util.Log
import com.facebook.FacebookSdk
import com.facebook.appevents.AppEventsLogger
import com.reelhome.app.BuildConfig

internal object MetaSink {
    private var logger: AppEventsLogger? = null

    // activateApp registers continuous lifecycle tracking, including unrelated Home
    // sessions. Use the SDK's deduplicated install request and explicit events only.
    @Suppress("DEPRECATION")
    @android.annotation.SuppressLint("VisibleForTests")
    fun send(app: Application, action: Action) {
        if (!Campaign.available) return
        runCatching {
            val events = logger ?: run {
                FacebookSdk.setApplicationId(BuildConfig.META_APP_ID)
                FacebookSdk.setClientToken(BuildConfig.META_CLIENT_TOKEN)
                FacebookSdk.sdkInitialize(app)
                FacebookSdk.fullyInitialize()
                FacebookSdk.setAdvertiserIDCollectionEnabled(true)
                FacebookSdk.publishInstallAsync(app, BuildConfig.META_APP_ID)
                AppEventsLogger.newLogger(app).also { logger = it }
            }
            events.logEvent(action.event)
            if (action == Action.OPEN) events.flush()
        }.onFailure { Log.w("Campaign", "Measurement unavailable") }
    }

    fun stop() {
        logger = null
        if (FacebookSdk.isInitialized()) runCatching { FacebookSdk.setAdvertiserIDCollectionEnabled(false) }
    }
}
