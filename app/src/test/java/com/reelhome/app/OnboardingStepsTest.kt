package com.reelhome.app

import com.reelhome.app.onboarding.OnboardingSteps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingStepsTest {

    @Test
    fun fullQuizHas27StepsPlusProfileScreen() {
        // Screens 1-27 are steps; screen 28 is the taste profile summary.
        assertEquals(27, OnboardingSteps.full.size)
    }

    @Test
    fun stepIdsAreUnique() {
        val ids = OnboardingSteps.full.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun quickModeIsShortAndIncludesNotifications() {
        assertTrue(OnboardingSteps.quick.size in 5..8)
        assertTrue(OnboardingSteps.quick.any { it.id == "notifications" })
    }

    @Test
    fun minNeverExceedsOptions() {
        OnboardingSteps.full.filter { it.options.isNotEmpty() }.forEach {
            assertTrue("${it.id} min too high", it.min <= it.options.size)
        }
    }
}
