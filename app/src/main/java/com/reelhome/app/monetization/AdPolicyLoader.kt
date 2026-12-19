package com.reelhome.app.monetization

import com.reelhome.app.BuildConfig
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import okhttp3.OkHttpClient
import okhttp3.Request

/** Public read-only configuration. No user identity or device data is included. */
class AdPolicyLoader @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json,
    private val ads: AdsManager
) {
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val anonKey = BuildConfig.SUPABASE_ANON_KEY
    private val isConfigured = baseUrl.isNotBlank() && anonKey.isNotBlank()

    /** Pulls ad frequency limits set in the admin dashboard, if any. */
    suspend fun load() = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext
        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/app_configuration?key=eq.ad_policy&select=value")
                .header("apikey", anonKey)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use
                val body = response.body?.string() ?: return@use
                val value = json.parseToJsonElement(body).let { it as? kotlinx.serialization.json.JsonArray }
                    ?.firstOrNull()?.jsonObject?.get("value") as? JsonObject ?: return@use
                fun long(name: String, fallback: Long) = value[name]?.jsonPrimitive?.long ?: fallback
                val defaults = AdPolicy()
                ads.updatePolicy(
                    AdPolicy(
                        nativeEveryRows = long("native_every_rows", defaults.nativeEveryRows.toLong()).toInt().coerceAtLeast(2),
                        interstitialEveryDetails = long("interstitial_every_details", defaults.interstitialEveryDetails.toLong()).toInt().coerceAtLeast(2),
                        interstitialMinIntervalMs = long("interstitial_min_interval_seconds", defaults.interstitialMinIntervalMs / 1000).coerceAtLeast(60) * 1000,
                        maxInterstitialsPerSession = long("max_interstitials_per_session", defaults.maxInterstitialsPerSession.toLong()).toInt().coerceIn(0, 10),
                        rewardedAdFreeMs = long("rewarded_ad_free_minutes", defaults.rewardedAdFreeMs / 60000).coerceIn(15L, 1440L) * 60000
                    )
                )
            }
        }
    }
}
