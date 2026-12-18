package com.cinehome.entertainment.launcher.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.cineDataStore: DataStore<Preferences> by preferencesDataStore(name = "cinehome_prefs")

/** App-level flags that decide where the splash screen sends the user. */
data class AppFlowState(
    val launcherIntroSeen: Boolean,
    val onboardingCompleted: Boolean
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    val appFlowState: Flow<AppFlowState> = context.cineDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppFlowState(
                launcherIntroSeen = prefs[LAUNCHER_INTRO_SEEN] ?: false,
                onboardingCompleted = prefs[ONBOARDING_COMPLETED] ?: false
            )
        }

    suspend fun setLauncherIntroSeen(seen: Boolean) {
        context.cineDataStore.edit { it[LAUNCHER_INTRO_SEEN] = seen }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.cineDataStore.edit { it[ONBOARDING_COMPLETED] = completed }
    }

    /** Clears the setup flags so the app runs its first-launch flow again. */
    suspend fun resetSetup() {
        context.cineDataStore.edit {
            it.remove(LAUNCHER_INTRO_SEEN)
            it.remove(ONBOARDING_COMPLETED)
        }
    }

    private companion object {
        val LAUNCHER_INTRO_SEEN = booleanPreferencesKey("launcher_intro_seen")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
