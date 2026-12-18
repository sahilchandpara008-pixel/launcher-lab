package com.reelhome.app.di

import android.content.Context
import androidx.room.Room
import com.reelhome.app.BuildConfig
import com.reelhome.app.data.catalog.CatalogRepository
import com.reelhome.app.data.catalog.DemoCatalogRepository
import com.reelhome.app.data.catalog.TmdbCatalogRepository
import com.reelhome.app.database.CacheDao
import com.reelhome.app.database.InteractionDao
import com.reelhome.app.database.ReelHomeDatabase
import com.reelhome.app.database.SearchHistoryDao
import com.reelhome.app.database.ShownRecommendationDao
import com.reelhome.app.database.WatchlistDao
import com.reelhome.app.network.TmdbApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun okHttp(): OkHttpClient {
        val key = BuildConfig.TMDB_API_KEY
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request()
                if (key.isBlank() || request.url.host != "api.themoviedb.org") {
                    return@addInterceptor chain.proceed(request)
                }
                // v4 read-access tokens are JWTs; v3 keys are short hex strings.
                val authed = if (key.startsWith("eyJ")) {
                    request.newBuilder().header("Authorization", "Bearer $key").build()
                } else {
                    val url = request.url.newBuilder().addQueryParameter("api_key", key).build()
                    request.newBuilder().url(url).build()
                }
                chain.proceed(authed)
            }
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
                }
            }
            .build()
    }

    @Provides
    @Singleton
    fun tmdbApi(client: OkHttpClient, json: Json): TmdbApi =
        Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/3/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TmdbApi::class.java)

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ReelHomeDatabase =
        Room.databaseBuilder(context, ReelHomeDatabase::class.java, "reelhome.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun watchlistDao(db: ReelHomeDatabase): WatchlistDao = db.watchlistDao()
    @Provides fun interactionDao(db: ReelHomeDatabase): InteractionDao = db.interactionDao()
    @Provides fun searchHistoryDao(db: ReelHomeDatabase): SearchHistoryDao = db.searchHistoryDao()
    @Provides fun cacheDao(db: ReelHomeDatabase): CacheDao = db.cacheDao()
    @Provides fun shownDao(db: ReelHomeDatabase): ShownRecommendationDao = db.shownRecommendationDao()

    /** TMDB when a key is configured, otherwise clearly labelled demo content. */
    @Provides
    @Singleton
    fun catalog(
        tmdb: Provider<TmdbCatalogRepository>,
        demo: Provider<DemoCatalogRepository>
    ): CatalogRepository =
        if (BuildConfig.TMDB_API_KEY.isBlank()) demo.get() else tmdb.get()
}
