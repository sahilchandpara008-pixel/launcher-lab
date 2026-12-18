package com.reelhome.app.sync

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reelhome.app.BuildConfig
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.library.LibraryRepository
import com.reelhome.app.data.preferences.TasteProfile
import com.reelhome.app.data.preferences.UserPreferencesRepository
import com.reelhome.app.monetization.AdPolicy
import com.reelhome.app.monetization.AdsManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private val Context.syncStore: DataStore<Preferences> by preferencesDataStore(name = "reelhome_sync")

sealed interface SyncState {
    /** No Supabase project configured in this build: everything stays on the phone. */
    data object NotConfigured : SyncState
    data object SignedOut : SyncState
    data class Synced(val at: Long) : SyncState
    data object Working : SyncState
    data class Failed(val message: String) : SyncState
}

@Serializable
private data class Session(val accessToken: String, val refreshToken: String, val userId: String, val expiresAt: Long)

/**
 * Optional guest-account sync to Supabase over its REST API. Only the taste
 * profile and watchlist are synced. The installed-app list and launcher
 * layout never leave the device. Row-level security on the server limits
 * every row to its owner (see backend/supabase/migrations).
 */
@Singleton
class SyncRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
    private val json: Json,
    private val preferences: UserPreferencesRepository,
    private val library: LibraryRepository,
    private val ads: AdsManager
) {
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val anonKey = BuildConfig.SUPABASE_ANON_KEY
    val isConfigured: Boolean = baseUrl.isNotBlank() && anonKey.isNotBlank()

    private val jsonType = "application/json".toMediaType()
    private val _state = MutableStateFlow<SyncState>(if (isConfigured) SyncState.SignedOut else SyncState.NotConfigured)
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private val sessionFlow: Flow<Session?> = context.syncStore.data.map { prefs ->
        prefs[SESSION]?.let { runCatching { json.decodeFromString(Session.serializer(), it) }.getOrNull() }
    }

    init {
        if (isConfigured) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching {
                    val last = context.syncStore.data.first()[LAST_SYNC]
                    if (sessionFlow.first() != null) _state.value = last?.let { SyncState.Synced(it) } ?: SyncState.SignedOut
                }
            }
        }
    }

    /** Creates an anonymous (guest) account if needed, then uploads profile and watchlist. */
    suspend fun syncNow(): SyncState = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext SyncState.NotConfigured
        _state.value = SyncState.Working
        val result = try {
            val session = validSession()
            uploadProfile(session, preferences.currentTasteProfile())
            uploadWatchlist(session, library.watchlistNow())
            val now = System.currentTimeMillis()
            context.syncStore.edit { it[LAST_SYNC] = now }
            SyncState.Synced(now)
        } catch (e: Exception) {
            SyncState.Failed(e.message ?: "Sync failed")
        }
        _state.value = result
        result
    }

    /** Deletes the server-side account and all its rows, then forgets the session. */
    suspend fun deleteAccount(): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext true
        val session = sessionFlow.first() ?: return@withContext true
        val ok = runCatching {
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/delete_my_account")
                .post("{}".toRequestBody(jsonType))
                .authed(session)
                .build()
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
        if (ok) {
            context.syncStore.edit { it.clear() }
            _state.value = SyncState.SignedOut
        }
        ok
    }

    /** Pulls ad frequency limits set in the admin dashboard, if any. */
    suspend fun loadRemoteConfig() = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext
        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/rest/v1/app_configuration?key=eq.ad_policy&select=value")
                .header("apikey", anonKey)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use
                val body = response.body?.string() ?: return@use
                val value = json.parseToJsonElement(body).let { it as? kotlinx.serialization.json.JsonArray }
                    ?.firstOrNull()?.jsonObject?.get("value") as? JsonObject ?: return@use
                fun long(name: String, fallback: Long) = value[name]?.jsonPrimitive?.long ?: fallback
                val defaults = AdPolicy()
                ads.updatePolicy(
                    AdPolicy(
                        nativeEveryRows = long("native_every_rows", defaults.nativeEveryRows.toLong()).toInt().coerceAtLeast(2),
                        interstitialEveryDetails = long("interstitial_every_details", defaults.interstitialEveryDetails.toLong()).toInt().coerceAtLeast(2),
                        interstitialMinIntervalMs = long("interstitial_min_interval_seconds", defaults.interstitialMinIntervalMs / 1000).coerceAtLeast(60) * 1000,
                        maxInterstitialsPerSession = long("max_interstitials_per_session", defaults.maxInterstitialsPerSession.toLong()).toInt().coerceIn(0, 10),
                        rewardedAdFreeMs = long("rewarded_ad_free_minutes", defaults.rewardedAdFreeMs / 60000) * 60000
                    )
                )
            }
        }
    }

    // ---------------------------------------------------------------- internals

    private suspend fun validSession(): Session {
        val existing = sessionFlow.first()
        val session = when {
            existing == null -> signInAnonymously()
            existing.expiresAt - 60 < System.currentTimeMillis() / 1000 -> refresh(existing)
            else -> existing
        }
        context.syncStore.edit { it[SESSION] = json.encodeToString(Session.serializer(), session) }
        return session
    }

    private fun signInAnonymously(): Session {
        val request = Request.Builder()
            .url("$baseUrl/auth/v1/signup")
            .header("apikey", anonKey)
            .post("{}".toRequestBody(jsonType))
            .build()
        return parseSession(execute(request))
    }

    private fun refresh(session: Session): Session {
        val body = buildJsonObject { put("refresh_token", session.refreshToken) }.toString()
        val request = Request.Builder()
            .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
            .header("apikey", anonKey)
            .post(body.toRequestBody(jsonType))
            .build()
        return parseSession(execute(request))
    }

    private fun parseSession(raw: String): Session {
        val obj = json.parseToJsonElement(raw).jsonObject
        val access = obj["access_token"]?.jsonPrimitive?.content ?: throw IOException("Guest sign-in isn't enabled on the server")
        val refresh = obj["refresh_token"]?.jsonPrimitive?.content.orEmpty()
        val expiresIn = obj["expires_in"]?.jsonPrimitive?.long ?: 3600
        val userId = obj["user"]?.jsonObject?.get("id")?.jsonPrimitive?.content ?: throw IOException("No user id returned")
        return Session(access, refresh, userId, System.currentTimeMillis() / 1000 + expiresIn)
    }

    private fun uploadProfile(session: Session, profile: TasteProfile) {
        val row = buildJsonObject {
            put("user_id", session.userId)
            put("answers", json.encodeToJsonElement(TasteProfile.serializer(), profile))
            put("updated_at", java.time.Instant.now().toString())
        }
        val request = Request.Builder()
            .url("$baseUrl/rest/v1/user_preferences?on_conflict=user_id")
            .header("Prefer", "resolution=merge-duplicates")
            .post(row.toString().toRequestBody(jsonType))
            .authed(session)
            .build()
        execute(request)
    }

    private fun uploadWatchlist(session: Session, titles: List<Title>) {
        val delete = Request.Builder()
            .url("$baseUrl/rest/v1/watchlists?user_id=eq.${session.userId}")
            .delete()
            .authed(session)
            .build()
        execute(delete)
        if (titles.isEmpty()) return
        val rows = buildJsonArray {
            titles.forEach { title ->
                add(buildJsonObject {
                    put("user_id", session.userId)
                    put("title_key", title.key)
                    put("title", json.encodeToJsonElement(Title.serializer(), title))
                })
            }
        }
        val insert = Request.Builder()
            .url("$baseUrl/rest/v1/watchlists")
            .post(rows.toString().toRequestBody(jsonType))
            .authed(session)
            .build()
        execute(insert)
    }

    private fun Request.Builder.authed(session: Session) = this
        .header("apikey", anonKey)
        .header("Authorization", "Bearer ${session.accessToken}")

    private fun execute(request: Request): String =
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("Server error ${response.code}")
            body
        }

    private companion object {
        val SESSION = stringPreferencesKey("session")
        val LAST_SYNC = longPreferencesKey("last_sync")
    }
}
