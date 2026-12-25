package com.reelhome.app.monetization

import com.reelhome.app.analytics.Action
import kotlinx.serialization.json.*

internal const val API_ROOT = "https://reelhome-control.help-raxmon.workers.dev/api/v1/android"

internal data class RemoteRules(
    val ads: AdPolicy,
    val analytics: Set<Action>,
    val meta: Set<Action>
)

internal fun parseRules(raw: String): RemoteRules? = runCatching {
    require(raw.length <= 16384)
    val obj = Json.parseToJsonElement(raw).jsonObject
    require(obj["schema"] == JsonPrimitive(1) && obj["package"] == JsonPrimitive("com.reelhome.app"))
    val a = obj.getValue("ads").jsonObject
    fun flag(key: String): Boolean {
        val field = a.getValue(key).jsonPrimitive
        require(!field.isString)
        return field.boolean
    }
    fun number(key: String, range: IntRange): Int {
        val field = a.getValue(key).jsonPrimitive
        require(!field.isString)
        return field.int.also { require(it in range) }
    }
    fun events(key: String): Set<Action> {
        val names = (obj[key] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: return emptySet()
        return Action.entries.filterTo(mutableSetOf()) { it.event in names }
    }
    RemoteRules(
        AdPolicy(
            enabled = flag("enabled"),
            nativeEnabled = flag("native"),
            detailsEnabled = "native_details" in a && flag("native_details"),
            searchEnabled = "native_search" in a && flag("native_search"),
            searchAfterRows = if ("search_after_rows" in a) number("search_after_rows", 2..10) else 2,
            interstitialEnabled = flag("interstitial"),
            rewardedEnabled = flag("rewarded"),
            nativeEveryRows = number("native_every_rows", 3..100),
            interstitialEveryDetails = number("interstitial_every_details", 4..100),
            interstitialMinIntervalMs = number("interstitial_min_interval_seconds", 120..86400) * 1000L,
            maxInterstitialsPerSession = number("max_interstitials_per_session", 0..5),
            rewardedAdFreeMs = number("rewarded_ad_free_minutes", 15..1440) * 60000L
        ), events("analytics_events") - Action.LAUNCHER_ACTIVATED,
        // Both Meta launcher events follow the dashboard's Home intro switch.
        events("meta_events").let { enabled ->
            if (Action.INTRO_DONE in enabled) enabled + Action.LAUNCHER_ACTIVATED
            else enabled - Action.LAUNCHER_ACTIVATED
        }
    )
}.getOrNull()
