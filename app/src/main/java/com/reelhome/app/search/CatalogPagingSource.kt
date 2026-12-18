package com.reelhome.app.search

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.reelhome.app.core.model.Title
import com.reelhome.app.core.model.TitlePage

/** Pages through search or discover results. Errors surface as LoadState.Error. */
class CatalogPagingSource(
    private val fetch: suspend (page: Int) -> TitlePage
) : PagingSource<Int, Title>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Title> {
        val page = params.key ?: 1
        return try {
            val result = fetch(page)
            LoadResult.Page(
                data = result.results,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (page >= result.totalPages || result.results.isEmpty()) null else page + 1
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Title>): Int? = null
}
