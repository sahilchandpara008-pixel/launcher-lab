package com.reelhome.app

import com.reelhome.app.core.model.MediaType
import com.reelhome.app.data.catalog.TmdbCatalogRepository
import com.reelhome.app.database.CacheDao
import com.reelhome.app.database.CacheEntity
import com.reelhome.app.di.AppModule
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import retrofit2.HttpException

class MovieDetailsTest {
    private val noCache = object : CacheDao {
        override suspend fun get(key: String): CacheEntity? = null
        override suspend fun put(entity: CacheEntity) = Unit
        override suspend fun clear() = Unit
    }

    private fun catalog(client: OkHttpClient): TmdbCatalogRepository {
        val json = AppModule.json()
        return TmdbCatalogRepository(AppModule.tmdbApi(client, json), noCache, json)
    }

    private val requests = mutableListOf<String>()
    private fun simulated(code: Int) = catalog(OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        val sections = request.url.queryParameter("append_to_response") ?: ""
        requests.add(sections)
        val minimal = sections == "credits,videos"
        val json = if (minimal) """{"id":157336,"title":"Interstellar","release_date":"2014-11-05"}""" else "{}"
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            .code(if (minimal) 200 else code).message("test").body(json.toResponseBody()).build()
    }.build())

    @Test fun transientFailureLoadsCoreDetails() = runBlocking {
        val result = simulated(502).details(MediaType.MOVIE, 157336)
        assertEquals("Interstellar", result.title.name)
        assertEquals(2, requests.size)
        assertEquals("credits,videos", requests.last())
    }

    @Test fun invalidAppendedPayloadLoadsCoreDetails() = runBlocking {
        assertEquals("Interstellar", simulated(200).details(MediaType.MOVIE, 157336).title.name)
        assertEquals(2, requests.size)
    }

    @Test fun invalidTitleIsNotRetried() = runBlocking {
        val failure = runCatching { simulated(404).details(MediaType.MOVIE, 0) }.exceptionOrNull()
        assertTrue(failure is HttpException && failure.code() == 404)
        assertEquals(1, requests.size)
    }

    @Test fun rateLimitsStopAfterTwoRetries() = kotlinx.coroutines.test.runTest {
        val failure = runCatching { simulated(429).details(MediaType.MOVIE, 157336) }.exceptionOrNull()
        assertTrue(failure is HttpException && failure.code() == 429)
        assertEquals(3, requests.size)
        assertEquals(1, requests.distinct().size)
    }

    @Test fun liveCatalogDecodesInTheAndroidClient() {
        assumeTrue(System.getenv("VERIFY_LIVE_CATALOG") == "true")
        runBlocking {
            val repo = catalog(AppModule.okHttp())
            val film = repo.details(MediaType.MOVIE, 157336)
            assertEquals("Interstellar", film.title.name)
            assertTrue(film.cast.isNotEmpty() && film.trailerUrl != null)
            assertTrue(film.providers != null && film.recommended.isNotEmpty())
            assertEquals("Breaking Bad", repo.details(MediaType.TV, 1396).title.name)
            assertTrue(repo.episodes(1396, 1).isNotEmpty())
            assertTrue(repo.providers().isNotEmpty())
        }
    }
}
