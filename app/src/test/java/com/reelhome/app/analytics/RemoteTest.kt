package com.reelhome.app.analytics

import com.reelhome.app.monetization.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class RemoteTest {
    private val sample = """{"schema":1,"package":"com.reelhome.app","ads":{"enabled":true,"native":true,"interstitial":true,"rewarded":true,"native_every_rows":4,"interstitial_every_details":4,"interstitial_min_interval_seconds":240,"max_interstitials_per_session":3,"rewarded_ad_free_minutes":120},"analytics_events":[],"meta_events":[]}"""

    @Test fun defaultsMatchPublishedSchema() {
        val rules = requireNotNull(parseRules(sample))
        assertEquals(AdPolicy(), rules.ads)
        assertTrue(rules.analytics.isEmpty() && rules.meta.isEmpty())
    }

    @Test fun nativePlacementsAreIndependentAndBounded() {
        val raw = sample.replace(""""native":true""",
            """"native":false,"native_details":true,"native_search":true,"search_after_rows":2""")
        val ads = requireNotNull(parseRules(raw)).ads
        assertFalse(ads.nativeEnabled)
        assertTrue(ads.detailsEnabled && ads.searchEnabled)
        assertEquals(2, ads.searchAfterRows)
        assertNull(parseRules(raw.replace("rows\":2,", "rows\":1,")))
        assertNull(parseRules(raw.replace("native_search\":true", "native_search\":42")))
    }

    @Test fun rejectMalformedUnsafeAndForeignPolicy() {
        listOf("", "{}", sample.replace("240", "1"), sample.replace("true", "0"),
            sample.replace("reelhome", "other"), sample.replace("120", "999999"),
            sample + " ".repeat(17000)).forEach { assertNull(parseRules(it)) }
    }

    @Test fun controlsAndAllowlist() {
        val raw = sample.replace("true", "false").replaceFirst("[]", """["share_tap","unknown"]""")
        val rules = requireNotNull(parseRules(raw))
        assertFalse(rules.ads.enabled || rules.ads.nativeEnabled || rules.ads.interstitialEnabled || rules.ads.rewardedEnabled)
        assertEquals(setOf(Action.SHARE), rules.analytics)
        assertTrue(rules.meta.isEmpty())
    }

    @Test fun homeConversionUsesOnlyMetaHomeSwitch() {
        val raw = sample.replace("[]", """["fb_mobile_activate_app","home_intro_complete"]""")
        val rules = requireNotNull(parseRules(raw))
        assertTrue(Action.LAUNCHER_ACTIVATED in rules.meta)
        assertFalse(Action.LAUNCHER_ACTIVATED in rules.analytics)
        val sent = mutableListOf<Action>()
        val gate = Gate(true) { sent.add(it) }
        gate.consent(true, rules.meta)
        gate.record(Action.INTRO_DONE)
        assertFalse(Action.LAUNCHER_ACTIVATED in sent)
        gate.record(Action.LAUNCHER_ACTIVATED)
        gate.consent(true, requireNotNull(parseRules(raw.replace("home_intro_complete","search_tab"))).meta)
        gate.record(Action.LAUNCHER_ACTIVATED)
        assertEquals(listOf(Action.OPEN, Action.INTRO_DONE, Action.LAUNCHER_ACTIVATED), sent)
    }

    @Test fun noIdentifiersOrContentFields() {
        val keys = setOf("schema","package","version_code","event","event_id","event_time","consent")
        Action.entries.forEach {
            val event = Json.parseToJsonElement(eventBody(it,"test",1234L,17)).jsonObject
            assertEquals(keys,event.keys)
            assertEquals(it.event,event.getValue("event").jsonPrimitive.content)
        }
    }
}
