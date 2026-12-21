package com.reelhome.app.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** A saved title. [titleJson] is the serialized Title so the list works offline. */
@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val titleKey: String,
    val titleJson: String,
    val addedAt: Long
)

/** Signals the recommendation engine learns from. */
@Entity(tableName = "interactions")
data class InteractionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleKey: String,
    val kind: String,
    val titleJson: String,
    val at: Long
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val at: Long
)

/** Last good API responses, for offline use. */
@Entity(tableName = "cache")
data class CacheEntity(
    @PrimaryKey val key: String,
    val json: String,
    val savedAt: Long
)

/** Recommendations already shown, so the same picks don't repeat. */
@Entity(tableName = "shown_recommendations")
data class ShownRecommendationEntity(
    @PrimaryKey val titleKey: String,
    val shownAt: Long
)

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WatchlistEntity>>

    @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
    suspend fun all(): List<WatchlistEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist WHERE titleKey = :key)")
    fun observeContains(key: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(entity: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE titleKey = :key")
    suspend fun remove(key: String)

    @Query("DELETE FROM watchlist")
    suspend fun clear()
}

@Dao
interface InteractionDao {
    @Insert
    suspend fun add(entity: InteractionEntity)

    @Query("SELECT * FROM interactions ORDER BY at DESC LIMIT :limit")
    suspend fun recent(limit: Int = 500): List<InteractionEntity>

    @Query("SELECT * FROM interactions WHERE kind = :kind ORDER BY at DESC LIMIT :limit")
    fun observeByKind(kind: String, limit: Int = 30): Flow<List<InteractionEntity>>

    @Query("SELECT * FROM interactions WHERE titleKey = :key ORDER BY at DESC")
    fun observeForTitle(key: String): Flow<List<InteractionEntity>>

    @Query("DELETE FROM interactions WHERE titleKey = :key AND kind IN (:kinds)")
    suspend fun removeKinds(key: String, kinds: List<String>)

    @Query("DELETE FROM interactions WHERE kind IN (:kinds)")
    suspend fun clearKinds(kinds: List<String>)

    @Query("DELETE FROM interactions")
    suspend fun clear()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY at DESC LIMIT 12")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE `query` = :query")
    suspend fun remove(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()
}

@Dao
interface CacheDao {
    @Query("SELECT * FROM cache WHERE `key` = :key")
    suspend fun get(key: String): CacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: CacheEntity)

    @Query("DELETE FROM cache")
    suspend fun clear()
}

@Dao
interface ShownRecommendationDao {
    @Query("SELECT * FROM shown_recommendations WHERE shownAt > :since")
    suspend fun shownSince(since: Long): List<ShownRecommendationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markShown(entities: List<ShownRecommendationEntity>)

    @Query("DELETE FROM shown_recommendations")
    suspend fun clear()
}

@Database(
    entities = [
        WatchlistEntity::class,
        InteractionEntity::class,
        SearchHistoryEntity::class,
        CacheEntity::class,
        ShownRecommendationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ReelHomeDatabase : RoomDatabase() {
    abstract fun watchlistDao(): WatchlistDao
    abstract fun interactionDao(): InteractionDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun cacheDao(): CacheDao
    abstract fun shownRecommendationDao(): ShownRecommendationDao
}
