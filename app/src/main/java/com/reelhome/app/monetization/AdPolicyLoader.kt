package com.reelhome.app.monetization

import android.content.Context
import com.reelhome.app.BuildConfig
import com.reelhome.app.analytics.Campaign
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class AdPolicyLoader @Inject constructor(
    @ApplicationContext context: Context,
    private val ads: AdsManager
) {
    private val prefs = context.getSharedPreferences("published_ads_v1", Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .callTimeout(6, TimeUnit.SECONDS).build()
    private var lastAttempt = 0L

    suspend fun load() {
        if (BuildConfig.DEBUG || BuildConfig.APPLICATION_ID != "com.reelhome.app") return
        val now = System.currentTimeMillis()
        if (now - lastAttempt in 0L..59999L) return
        lastAttempt = now
        // Only ad limits may be reused offline. Measurement always needs a live policy.
        val cached = if (now - prefs.getLong("at", 0L) in 0L..86400000L)
            parseRules(prefs.getString("raw", null).orEmpty())?.ads else null
        ads.updatePolicy(cached ?: AdPolicy())
        val raw = withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url("$API_ROOT/config").header("Accept", "application/json").build()
                client.newCall(req).execute().use { response ->
                    require(response.code == 200 && response.body?.contentType()?.subtype == "json")
                    response.peekBody(16385L).string().also { require(it.toByteArray().size <= 16384) }
                }
            }.getOrNull()
        }
        val rules = raw?.let(::parseRules)
        Campaign.configure(rules)
        if (rules != null) {
            prefs.edit().putString("raw", raw).putLong("at", now).apply()
            ads.updatePolicy(rules.ads)
        }
    }
}
