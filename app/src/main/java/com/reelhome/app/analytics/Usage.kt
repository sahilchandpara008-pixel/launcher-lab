package com.reelhome.app.analytics

import android.app.Application
import android.content.Context
import com.reelhome.app.BuildConfig
import com.reelhome.app.monetization.API_ROOT
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

internal fun eventBody(action: Action, id: String, seconds: Long, version: Int) = buildJsonObject {
    put("schema", 1)
    put("package", "com.reelhome.app")
    put("version_code", version)
    put("event", action.event)
    put("event_id", id)
    put("event_time", seconds)
    put("consent", true)
}.toString()

// First-party counters only. No persistent identifier, no title fields, no replay.
internal object Usage {
    val enabled = MutableStateFlow(false)
    val offered = MutableStateFlow(false)
    private lateinit var app: Application
    private val prefs get() = app.getSharedPreferences("usage_v1", Context.MODE_PRIVATE)
    private val client by lazy {
        OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .retryOnConnectionFailure(false).callTimeout(6, TimeUnit.SECONDS).build()
    }
    private var allowed = emptySet<Action>()
    private var opened = false

    @Synchronized fun start(application: Application) {
        if (BuildConfig.DEBUG || BuildConfig.APPLICATION_ID != "com.reelhome.app") return
        app = application
        enabled.value = prefs.getBoolean("opt_in", false)
    }

    @Synchronized fun configure(events: Set<Action>) {
        if (!::app.isInitialized) return
        if (allowed.isNotEmpty() && !events.containsAll(allowed)) client.dispatcher.cancelAll()
        allowed = events
        offered.value = events.isNotEmpty()
        record(Action.OPEN)
    }

    @Synchronized fun choose(accept: Boolean) {
        if (!::app.isInitialized) return
        enabled.value = accept
        prefs.edit().putBoolean("opt_in", accept).apply()
        if (!accept) client.dispatcher.cancelAll() else record(Action.OPEN)
    }

    @Synchronized fun record(action: Action) {
        if (!enabled.value || action !in allowed || (action == Action.OPEN && opened)) return
        if (action == Action.OPEN) opened = true
        runCatching {
            if (client.dispatcher.queuedCallsCount() >= 16) return
            val json = eventBody(action, UUID.randomUUID().toString(), System.currentTimeMillis() / 1000, BuildConfig.VERSION_CODE)
            val request = Request.Builder().url("$API_ROOT/events")
                .post(json.toRequestBody("application/json".toMediaType())).build()
            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: java.io.IOException) = Unit
                override fun onResponse(call: Call, response: Response) = response.close()
            })
        }
    }
}
