package com.reelhome.app

import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import com.reelhome.app.core.model.*
import com.reelhome.app.search.CatalogPagingSource
import com.reelhome.app.search.MorePages
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CatalogPagingTest {
    private val first = LoadParams.Refresh<Int>(null, 20, false)
    private val movie = Title(9L, MediaType.MOVIE, "Example")

    @Test fun skipsEmptyFilteredPagesAndKeepsDifferentMediaTypes() = runBlocking {
        val source = CatalogPagingSource { page ->
            TitlePage(if (page < 3) emptyList() else listOf(movie, movie, movie.copy(type = MediaType.TV)), page, 7)
        }
        val page = source.load(first) as LoadResult.Page
        assertEquals(2, page.data.size)
        assertEquals(4, page.nextKey)
    }

    @Test fun boundedSearchResumesWithoutRefetching() = runBlocking {
        val requests = mutableListOf<Int>()
        val source = CatalogPagingSource { page ->
            requests.add(page)
            TitlePage(if (page == 5) listOf(movie) else emptyList(), page, 5)
        }
        assertTrue((source.load(first) as LoadResult.Error).throwable is MorePages)
        assertEquals(4, requests.size)
        assertNull((source.load(first) as LoadResult.Page).nextKey)
        assertEquals((1..5).toList(), requests)
    }

    @Test fun lastEmptyPageStops() = runBlocking {
        val source = CatalogPagingSource { TitlePage(emptyList(), it, 1) }
        assertNull((source.load(first) as LoadResult.Page).nextKey)
    }

    @Test(expected = kotlinx.coroutines.CancellationException::class)
    fun cancelledSearchIsNotAnErrorScreen() {
        runBlocking { CatalogPagingSource { throw kotlinx.coroutines.CancellationException() }.load(first) }
    }
}
