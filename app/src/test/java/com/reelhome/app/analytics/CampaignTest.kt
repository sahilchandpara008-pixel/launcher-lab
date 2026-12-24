package com.reelhome.app.analytics

import org.junit.Assert.*
import org.junit.Test

class CampaignTest {
    @Test fun noCredentialsNoEvents() {
        val gate = Gate(false) { fail("Event without configuration") }
        gate.consent(true, Action.entries.toSet())
        Action.entries.forEach(gate::record)
    }

    @Test fun noReplayNoDuplicateActivationAndStopOnWithdrawal() {
        val sent = mutableListOf<Action>()
        val gate = Gate(true) { sent.add(it) }
        Action.entries.forEach(gate::record)
        assertTrue(sent.isEmpty())
        gate.consent(true, Action.entries.toSet())
        gate.consent(true, Action.entries.toSet())
        Action.entries.forEach(gate::record)
        gate.consent(false, Action.entries.toSet())
        Action.entries.forEach(gate::record)
        gate.consent(true, Action.entries.toSet())
        assertEquals(Action.entries.toList(), sent)
    }

    @Test fun everyEventRequiresConsentAndItsOwnPublishedSwitch() {
        assertEquals(27, Action.entries.size)
        for (target in Action.entries) {
            val sent = mutableListOf<Action>()
            val gate = Gate(true) { sent.add(it) }
            val policy = setOf(Action.OPEN, target)
            gate.consent(false, policy)
            Action.entries.forEach(gate::record)
            gate.consent(true, policy - Action.OPEN)
            Action.entries.forEach(gate::record)
            assertTrue(sent.isEmpty())
            gate.consent(true, policy)
            Action.entries.forEach(gate::record)
            gate.consent(true, emptySet())
            Action.entries.forEach(gate::record)
            assertEquals(target.event, policy.toList(), sent)
        }
    }

    @Test fun livePolicyReplacementRemovesPreviouslyAllowedActions() {
        val sent = mutableListOf<Action>()
        val gate = Gate(true) { sent.add(it) }
        gate.consent(true, setOf(Action.OPEN, Action.SEARCH))
        gate.record(Action.SEARCH)
        gate.consent(true, setOf(Action.OPEN, Action.SAVE))
        gate.record(Action.SEARCH)
        gate.record(Action.SAVE)
        assertEquals(listOf(Action.OPEN, Action.SEARCH, Action.SAVE), sent)
    }

    @Test fun confirmedRoleChangeWithPriorPermissionOnly() {
        val sample = HomeActivation()
        assertFalse(sample.observe(true, true))
        assertFalse(sample.observe(false, false))
        assertFalse(sample.observe(true, true))
        assertFalse(sample.observe(false, true))
        assertFalse(sample.observe(false, true))
        assertFalse(sample.observe(true, false))
        assertFalse(sample.observe(true, true))
        assertFalse(sample.observe(false, true))
        assertTrue(sample.observe(true, true))
        assertFalse(sample.observe(true, true))
        assertEquals("launcher_activated", Action.LAUNCHER_ACTIVATED.event)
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
