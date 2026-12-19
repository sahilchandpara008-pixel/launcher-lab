package com.reelhome.app

import com.reelhome.app.core.model.MediaType
import com.reelhome.app.data.catalog.DemoData
import com.reelhome.app.data.preferences.StepIds
import com.reelhome.app.onboarding.OnboardingSteps
import com.reelhome.app.onboarding.OnboardingUiState
import com.reelhome.app.onboarding.StepKind
import org.junit.Assert.*
import org.junit.Test

class ReferenceFlowTest {
    private val steps = OnboardingSteps.full
    private val initial = OnboardingUiState(
        ready = true, steps = steps, titles = DemoData.titles, actors = DemoData.actors,
        directors = DemoData.directors, loading = false, actorsLoading = false, directorsLoading = false
    )

    @Test fun fullPathCanReachSummaryWithMinimumSelections() {
        var state = initial
        for ((index, step) in steps.withIndex()) {
            state = state.copy(index = index)
            assertFalse(step.id, state.canContinue)
            val choices = when (step.kind) {
                StepKind.POSTER_GRID, StepKind.COMPARISON -> state.cardTitles.map { it.key }
                StepKind.PERSON_GRID -> state.people.map { it.id.toString() }
                else -> step.options.map { it.id }
            }
            assertFalse(step.id, state.catalogueMissing)
            state = state.copy(answers = state.answers + (step.id to choices.take(step.min)))
            assertTrue(step.id, state.canContinue)
            assertTrue(state.chapterProgress in 0f..1f)
        }
        assertEquals(1f, state.chapterProgress, .0001f)
        assertEquals(37, state.answers.size)
    }

    @Test fun cinemaAndSeriesTicketsUseTheRightKindOfTitle() {
        steps.filter { it.kind == StepKind.COMPARISON }.forEach { step ->
            val cards = initial.copy(index = steps.indexOf(step)).cardTitles
            assertEquals(4, cards.map { it.key }.distinct().size)
            val type = if (step.id == StepIds.MORE_TITLES) MediaType.TV else MediaType.MOVIE
            assertTrue(cards.all { it.type == type })
        }
    }

    @Test fun catalogueFailureDoesNotTrapTheUserOrBypassStaticQuestions() {
        val empty = initial.copy(titles = emptyList(), directors = emptyList(), actors = emptyList())
        assertFalse(empty.copy(loading = true).canContinue)
        steps.forEachIndexed { i, step ->
            assertEquals(step.id, step.options.isEmpty(), empty.copy(index = i).canContinue)
        }
    }

    @Test fun artLinksAreLocalAndUnique() {
        assertEquals(36, DemoData.titles.map { it.posterUrl }.distinct().size)
        assertTrue(DemoData.titles.all { it.posterUrl?.startsWith("file:///android_asset/reel/") == true })
        assertEquals(26, (DemoData.actors + DemoData.directors).mapNotNull { it.photoUrl }.distinct().size)
    }
}
