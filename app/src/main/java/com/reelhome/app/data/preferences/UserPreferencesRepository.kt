package com.reelhome.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.reelDataStore: DataStore<Preferences> by preferencesDataStore(name = "reelhome_prefs")

/** App-level flags that decide where the splash screen sends the user. */
data class AppFlowState(
    val launcherIntroSeen: Boolean,
    val onboardingCompleted: Boolean
)

/** Saved quiz position so an interrupted quiz resumes where it stopped. */
data class QuizProgress(val mode: String?, val stepIndex: Int, val stepId: String?)

data class AppSettings(
    val notificationsEnabled: Boolean = false,
    val adFreeUntil: Long = 0,
    val region: String = "IN"
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val data: Flow<Preferences> = context.reelDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }

    val appFlowState: Flow<AppFlowState> = data.map { prefs ->
        AppFlowState(
            launcherIntroSeen = prefs[LAUNCHER_INTRO_SEEN] ?: false,
            onboardingCompleted = prefs[ONBOARDING_COMPLETED] ?: false
        )
    }

    val tasteProfile: Flow<TasteProfile> = data.map { prefs ->
        prefs[TASTE_PROFILE]?.let { raw ->
            runCatching { json.decodeFromString(TasteProfile.serializer(), raw) }.getOrNull()
        } ?: TasteProfile()
    }

    val quizProgress: Flow<QuizProgress> = data.map { prefs ->
        QuizProgress(prefs[QUIZ_MODE], prefs[QUIZ_STEP] ?: 0, prefs[QUIZ_ID])
    }

    val settings: Flow<AppSettings> = data.map { prefs ->
        AppSettings(
            notificationsEnabled = prefs[NOTIFICATIONS_ENABLED] ?: false,
            adFreeUntil = prefs[AD_FREE_UNTIL] ?: 0L,
            region = prefs[REGION] ?: "IN"
        )
    }

    val notifiedTitles: Flow<Set<String>> = data.map { it[NOTIFIED_TITLES] ?: emptySet() }

    suspend fun setLauncherIntroSeen(seen: Boolean) {
        context.reelDataStore.edit { it[LAUNCHER_INTRO_SEEN] = seen }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.reelDataStore.edit {
            it[ONBOARDING_COMPLETED] = completed
            if (completed) {
                it.remove(QUIZ_MODE)
                it.remove(QUIZ_STEP)
                it.remove(QUIZ_ID)
            }
        }
    }

    suspend fun saveTasteProfile(profile: TasteProfile, mode: String?, stepIndex: Int, stepId: String?) {
        val encoded = json.encodeToString(TasteProfile.serializer(), profile.copy(updatedAt = System.currentTimeMillis()))
        context.reelDataStore.edit {
            it[TASTE_PROFILE] = encoded
            if (mode == null) it.remove(QUIZ_MODE) else it[QUIZ_MODE] = mode
            if (stepId == null) it.remove(QUIZ_ID) else it[QUIZ_ID] = stepId
            it[QUIZ_STEP] = stepIndex
        }
    }

    suspend fun currentTasteProfile(): TasteProfile = tasteProfile.first()

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.reelDataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setAdFreeUntil(until: Long) {
        context.reelDataStore.edit { it[AD_FREE_UNTIL] = until }
    }

    suspend fun markNotified(titleKey: String) {
        context.reelDataStore.edit { prefs ->
            val current = prefs[NOTIFIED_TITLES] ?: emptySet()
            prefs[NOTIFIED_TITLES] = (current + titleKey).toList().takeLast(200).toSet()
        }
    }

    /** Clears the setup flags so the app runs its first-launch flow again. */
    suspend fun resetSetup() {
        context.reelDataStore.edit {
            it.remove(LAUNCHER_INTRO_SEEN)
            it.remove(ONBOARDING_COMPLETED)
            it.remove(QUIZ_MODE)
            it.remove(QUIZ_STEP)
            it.remove(QUIZ_ID)
        }
    }

    /** Clear discovery preferences without changing the launcher layout or an earned ad break. */
    suspend fun clearPersonalData() {
        context.reelDataStore.edit {
            it.remove(TASTE_PROFILE)
            it.remove(QUIZ_MODE)
            it.remove(QUIZ_STEP)
            it.remove(QUIZ_ID)
            it.remove(NOTIFIED_TITLES)
            it.remove(ONBOARDING_COMPLETED)
            it[NOTIFICATIONS_ENABLED] = false
        }
    }

    private companion object {
        val LAUNCHER_INTRO_SEEN = booleanPreferencesKey("launcher_intro_seen")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val TASTE_PROFILE = stringPreferencesKey("taste_profile")
        val QUIZ_ID = stringPreferencesKey("quiz_step_id")
        val QUIZ_MODE = stringPreferencesKey("quiz_mode")
        val QUIZ_STEP = intPreferencesKey("quiz_step")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val AD_FREE_UNTIL = longPreferencesKey("ad_free_until")
        val REGION = stringPreferencesKey("region")
        val NOTIFIED_TITLES = stringSetPreferencesKey("notified_titles")
    }
}
