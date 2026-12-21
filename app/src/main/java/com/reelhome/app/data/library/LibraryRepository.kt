package com.reelhome.app.data.library

import com.reelhome.app.analytics.Action as CampaignAction
import com.reelhome.app.analytics.Campaign

import com.reelhome.app.core.model.Title
import com.reelhome.app.database.InteractionDao
import com.reelhome.app.database.InteractionEntity
import com.reelhome.app.database.SearchHistoryDao
import com.reelhome.app.database.SearchHistoryEntity
import com.reelhome.app.database.ShownRecommendationDao
import com.reelhome.app.database.WatchlistDao
import com.reelhome.app.database.WatchlistEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

enum class InteractionKind { VIEWED, LIKED, DISLIKED, WATCHED }

/** Recommendation signals derived from what the person did in the app. */
data class UserSignals(
    val liked: List<Title> = emptyList(),
    val disliked: List<Title> = emptyList(),
    val viewed: List<Title> = emptyList(),
    val watched: List<Title> = emptyList(),
    val watchlist: List<Title> = emptyList()
)

/** Watchlist, likes, views and search history. All stored on the device. */
@Singleton
class LibraryRepository @Inject constructor(
    private val watchlistDao: WatchlistDao,
    private val interactionDao: InteractionDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val shownDao: ShownRecommendationDao,
    private val json: Json
) {
    private fun encode(title: Title) = json.encodeToString(Title.serializer(), title)
    private fun decode(raw: String): Title? = runCatching { json.decodeFromString(Title.serializer(), raw) }.getOrNull()

    val watchlist: Flow<List<Title>> = watchlistDao.observeAll().map { list -> list.mapNotNull { decode(it.titleJson) } }

    fun isInWatchlist(key: String): Flow<Boolean> = watchlistDao.observeContains(key)

    suspend fun watchlistNow(): List<Title> = watchlistDao.all().mapNotNull { decode(it.titleJson) }

    suspend fun addToWatchlist(title: Title) {
        watchlistDao.add(WatchlistEntity(title.key, encode(title), System.currentTimeMillis()))
        Campaign.record(CampaignAction.SAVE)
    }

    suspend fun removeFromWatchlist(key: String) {
        watchlistDao.remove(key)
        Campaign.record(CampaignAction.REMOVE)
    }

    fun recentlyViewed(): Flow<List<Title>> =
        interactionDao.observeByKind(InteractionKind.VIEWED.name, limit = 60).map { list ->
            list.mapNotNull { decode(it.titleJson) }.distinctBy { it.key }.take(15)
        }

    fun reactionFor(key: String): Flow<InteractionKind?> = interactionDao.observeForTitle(key).map { list ->
        list.firstOrNull { it.kind == InteractionKind.LIKED.name || it.kind == InteractionKind.DISLIKED.name }
            ?.let { InteractionKind.valueOf(it.kind) }
    }

    fun isWatched(key: String): Flow<Boolean> = interactionDao.observeForTitle(key).map { list ->
        list.any { it.kind == InteractionKind.WATCHED.name }
    }

    suspend fun record(title: Title, kind: InteractionKind) {
        when (kind) {
            InteractionKind.LIKED, InteractionKind.DISLIKED ->
                interactionDao.removeKinds(title.key, listOf(InteractionKind.LIKED.name, InteractionKind.DISLIKED.name))
            InteractionKind.WATCHED -> interactionDao.removeKinds(title.key, listOf(InteractionKind.WATCHED.name))
            InteractionKind.VIEWED -> Unit
        }
        interactionDao.add(InteractionEntity(titleKey = title.key, kind = kind.name, titleJson = encode(title), at = System.currentTimeMillis()))
        Campaign.record(when (kind) {
            InteractionKind.VIEWED -> CampaignAction.DETAIL
            InteractionKind.LIKED -> CampaignAction.LIKE
            InteractionKind.DISLIKED -> CampaignAction.DISLIKE
            InteractionKind.WATCHED -> CampaignAction.WATCHED
        })
    }

    suspend fun clearReaction(title: Title) {
        interactionDao.removeKinds(title.key, listOf(InteractionKind.LIKED.name, InteractionKind.DISLIKED.name))
        Campaign.record(CampaignAction.CLEAR)
    }

    suspend fun unmarkWatched(title: Title) {
        interactionDao.removeKinds(title.key, listOf(InteractionKind.WATCHED.name))
        Campaign.record(CampaignAction.UNWATCHED)
    }

    suspend fun signals(): UserSignals {
        val recent = interactionDao.recent()
        fun of(kind: InteractionKind) = recent.filter { it.kind == kind.name }.mapNotNull { decode(it.titleJson) }.distinctBy { it.key }
        return UserSignals(
            liked = of(InteractionKind.LIKED),
            disliked = of(InteractionKind.DISLIKED),
            viewed = of(InteractionKind.VIEWED),
            watched = of(InteractionKind.WATCHED),
            watchlist = watchlistNow()
        )
    }

    // Recently shown recommendations (avoid repeats)
    suspend fun recentlyShown(withinMs: Long = 3L * 24 * 60 * 60 * 1000): Set<String> =
        shownDao.shownSince(System.currentTimeMillis() - withinMs).map { it.titleKey }.toSet()

    suspend fun markShown(keys: List<String>) {
        val now = System.currentTimeMillis()
        shownDao.markShown(keys.map { com.reelhome.app.database.ShownRecommendationEntity(it, now) })
    }

    // Search history
    val searchHistory: Flow<List<String>> = searchHistoryDao.observeRecent().map { list -> list.map { it.query } }

    suspend fun addSearch(query: String) {
        val q = query.trim()
        if (q.length >= 2) searchHistoryDao.add(SearchHistoryEntity(q, System.currentTimeMillis()))
    }

    suspend fun removeSearch(query: String) = searchHistoryDao.remove(query)

    suspend fun clearHistory() {
        interactionDao.clearKinds(listOf(InteractionKind.VIEWED.name, InteractionKind.WATCHED.name))
        searchHistoryDao.clear()
    }

    suspend fun clearEverything() {
        watchlistDao.clear()
        interactionDao.clear()
        searchHistoryDao.clear()
        shownDao.clear()
    }
}
