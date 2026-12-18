package com.cinehome.entertainment.launcher.splash

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinehome.entertainment.launcher.data.preferences.UserPreferencesRepository
import com.cinehome.entertainment.launcher.navigation.Routes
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
    preferences: UserPreferencesRepository
) : ViewModel() {

    private val _destination = MutableStateFlow<String?>(null)
    val destination: StateFlow<String?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            val state = preferences.appFlowState.first()

            // Keep the logo animation on screen long enough to finish.
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            if (elapsed < MIN_SPLASH_MS) delay(MIN_SPLASH_MS - elapsed)

            _destination.value = when {
                !state.launcherIntroSeen -> Routes.LAUNCHER_INTRO
                !state.onboardingCompleted -> Routes.ONBOARDING
                else -> Routes.MAIN
            }
        }
    }

    private companion object {
        const val MIN_SPLASH_MS = 1400L
    }
}
