package com.reelhome.app

import com.reelhome.app.monetization.AdSlot
import com.reelhome.app.monetization.adReason
import com.reelhome.app.monetization.consentReason
import org.junit.Assert.*
import org.junit.Test

class AdSlotTest {
    @Test fun nativeRetryIsBoundedAndExcludesNoFill() {
        for (code in 0..5) {
            assertEquals(code == 0 || code == 2, com.reelhome.app.monetization.retryNative(0, code))
            assertFalse(com.reelhome.app.monetization.retryNative(1, code))
        }
    }

    private var time = 0L
    private val slot = AdSlot<String> { time }

    @Test fun failuresBackOffAndRecoverOnDemand() {
        repeat(6) { n ->
            slot.failed(slot.begin()!!)
            time += (60_000L shl n.coerceAtMost(3)) - 1
            assertNull(slot.begin())
            time++
        }
        slot.loaded(slot.begin()!!, "ready")
        assertEquals("ready", slot.take())
        slot.failed(slot.begin()!!)
        time += 60_000L
        assertNotNull(slot.begin())
    }

    @Test fun requestsAreSingleFlightAndSingleUse() {
        val id = slot.begin()!!
        assertNull(slot.begin())
        slot.loaded(id, "ready")
        assertNull(slot.begin())
        assertEquals("ready", slot.take())
        assertNull(slot.take())
        assertNotNull(slot.begin())
    }

    @Test fun pausesInvalidateInFlightCallbacks() {
        val old = slot.begin()!!
        slot.reset()
        val fresh = slot.begin()!!
        slot.loaded(old, "stale")
        assertNull(slot.take())
        slot.loaded(fresh, "current")
        slot.failed(old)
        assertEquals("current", slot.take())
    }

    @Test fun expiredAdsCannotBeShown() {
        slot.loaded(slot.begin()!!, "stale")
        time += 55 * 60_000L
        assertNull(slot.take())
        assertNotNull(slot.begin())
    }

    @Test fun stalledRequestCanBeReplacedWithoutAcceptingLateCallbacks() {
        val stalled = slot.begin()!!
        time = 119_999L
        assertNull(slot.begin())
        time++
        val replacement = slot.begin()!!
        slot.loaded(stalled, "late")
        slot.failed(stalled)
        assertNull(slot.take())
        slot.loaded(replacement, "fresh")
        assertEquals("fresh", slot.take())
    }

    @Test fun diagnosticsDoNotLeakTheSdkMessage() {
        assertEquals("missing-form", consentReason("Publisher misconfiguration: no form(s) configured for the input app ID"))
        assertEquals("unknown", consentReason("private values"))
        assertEquals("no-fill", adReason("No fill."))
        assertEquals("internal", adReason("Internal error."))
    }
}
