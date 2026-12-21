package com.reelhome.app.analytics

import org.junit.Assert.*
import org.junit.Test

class CampaignTest {
    @Test fun noCredentialsNoEvents() {
        val gate = Gate(false) { fail("Event without configuration") }
        gate.consent(true)
        Action.entries.forEach(gate::record)
    }

    @Test fun noReplayNoDuplicateActivationAndStopOnWithdrawal() {
        val sent = mutableListOf<Action>()
        val gate = Gate(true) { sent.add(it) }
        Action.entries.forEach(gate::record)
        assertTrue(sent.isEmpty())
        gate.consent(true)
        gate.consent(true)
        Action.entries.forEach(gate::record)
        gate.consent(false)
        Action.entries.forEach(gate::record)
        gate.consent(true)
        assertEquals(Action.entries.toList(), sent)
    }

    @Test fun constrainedUniqueNames() {
        val names = Action.entries.map { it.event }
        assertEquals(names.size, names.distinct().size)
        assertTrue(names.all { it.matches(Regex("[a-z_]{1,40}")) })
        assertEquals("fb_mobile_search", Action.SEARCH.event)
        assertEquals("fb_mobile_content_view", Action.DETAIL.event)
        assertEquals("fb_mobile_add_to_wishlist", Action.SAVE.event)
    }
}
