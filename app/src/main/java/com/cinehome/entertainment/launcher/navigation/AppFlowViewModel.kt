package com.cinehome.entertainment.launcher.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinehome.entertainment.launcher.data.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Writes the first-launch flags. Each call saves first and only then runs
 * [onDone], so the next screen never reads a stale value.
 */
@HiltViewModel
class AppFlowViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    fun markLauncherIntroSeen(onDone: () -> Unit) {
        viewModelScope.launch {
            preferences.setLauncherIntroSeen(true)
            onDone()
        }
    }

    fun completeOnboarding(onDone: () -> Unit) {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(true)
            onDone()
        }
    }

    fun resetSetup(onDone: () -> Unit) {
        viewModelScope.launch {
            preferences.resetSetup()
            onDone()
        }
    }
}
