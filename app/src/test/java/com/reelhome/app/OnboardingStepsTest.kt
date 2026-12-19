package com.reelhome.app

import com.reelhome.app.onboarding.OnboardingSteps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingStepsTest {

    @Test
    fun fullQuizHasFourChaptersAndThreeSingleTicketPicks() {
        val steps = OnboardingSteps.full
        assertEquals(37, steps.size)
        assertEquals(listOf(8, 10, 12, 7), (0..3).map { chapter -> steps.count { it.chapter == chapter } })
        val tickets = steps.filter { it.kind.name == "COMPARISON" }
        assertEquals(listOf("comparison_1", "comparison_2", "more_titles"), tickets.map { it.id })
        assertTrue(tickets.all { it.min == 1 && it.max == 1 })
        assertEquals(2, steps.first { it.id == "languages" }.min)
        assertEquals(1, steps.first { it.id == "countries" }.max)
        assertTrue(steps.all { it.options.map { option -> option.id }.distinct().size == it.options.size })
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
    fun bothQuizPathsStartWithTwoFavouritesAndReachFourChapters() {
        for (steps in listOf(OnboardingSteps.full, OnboardingSteps.quick)) {
            assertEquals("favourite_movies", steps.first().id)
            assertEquals(2, steps.first().min)
            val chapters = steps.map { OnboardingSteps.chapter(it.id) }
            assertEquals(chapters.sorted(), chapters)
            assertEquals(listOf(0, 1, 2, 3), chapters.distinct())
            assertEquals("notifications", steps.last().id)
            assertEquals(2, steps.last().min)
        }
    }

    @Test
    fun minNeverExceedsOptions() {
        OnboardingSteps.full.filter { it.options.isNotEmpty() }.forEach {
            assertTrue("${it.id} min too high", it.min <= it.options.size)
        }
    }
}
