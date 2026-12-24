package com.reelhome.app.splash

import com.reelhome.app.data.preferences.StepIds
import android.os.SystemClock
import com.reelhome.app.launcher.data.LauncherLayoutRepository
import com.reelhome.app.launcher.data.LayoutOps
import java.io.IOException
import com.reelhome.app.onboarding.OnboardingSteps
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reelhome.app.data.preferences.UserPreferencesRepository
import com.reelhome.app.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Reads the saved setup state and picks the first screen. No ads at startup. */
@HiltViewModel
class SplashViewModel @Inject constructor(
    preferences: UserPreferencesRepository,
    campaign: InstallCampaign,
    layout: LauncherLayoutRepository
) : ViewModel() {

    private val _destination = MutableStateFlow<String?>(null)
    val destination: StateFlow<String?> = _destination.asStateFlow()

    private val fast = kotlinx.coroutines.CompletableDeferred<Unit>()
    fun accelerate() { fast.complete(Unit) }

    init {
        viewModelScope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            val state = preferences.appFlowState.first()

            val invite = !state.onboardingCompleted && !state.launcherIntroSeen && campaign.invite()
            if (invite) {
                // Seed only the optional launcher's local layout. Never change the Android role.
                try {
                    layout.update(LayoutOps::campaignLayout)
                } catch (_: IOException) {
                    // A storage error must not block the movie app.
                }
            }
            if (!invite && !state.launcherIntroSeen) preferences.setLauncherIntroSeen(true)

            // Keep the logo animation on screen long enough to finish.
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            if (elapsed < MIN_SPLASH_MS) {
                kotlinx.coroutines.withTimeoutOrNull(MIN_SPLASH_MS - elapsed) {
                    fast.await()
                    delay(305)
                }
            }
            val progress = preferences.quizProgress.first()

            _destination.value = when {
                invite -> Routes.LAUNCHER_INTRO
                !state.onboardingCompleted && progress.stepId == StepIds.PROFILE -> Routes.tasteProfile(true)
                !state.onboardingCompleted -> Routes.quiz(progress.mode ?: OnboardingSteps.MODE_FULL)
                else -> Routes.MAIN
            }
        }
    }

    private companion object {
        const val MIN_SPLASH_MS = 1550L
    }
}
