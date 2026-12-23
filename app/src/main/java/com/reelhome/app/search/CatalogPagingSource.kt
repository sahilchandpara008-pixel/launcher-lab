package com.reelhome.app.search

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.reelhome.app.core.model.Title
import com.reelhome.app.core.model.TitlePage

// Filtered results sometimes contain only people or a different media type.
internal class MorePages : Exception()

/** Pages through search or discover results. Errors surface as LoadState.Error. */
class CatalogPagingSource(
    private val fetch: suspend (page: Int) -> TitlePage
) : PagingSource<Int, Title>() {

    private var continuation: Pair<Int, Int>? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Title> {
        val start = params.key ?: 1
        var page = continuation?.takeIf { it.first == start }?.second ?: start
        return try {
            // Bound automatic work on a slow network. Let the user continue explicitly.
            repeat(4) {
                val result = fetch(page)
                val last = page >= result.totalPages.coerceAtMost(500)
                if (result.results.isNotEmpty() || last) {
                    continuation = null
                    return LoadResult.Page(
                        data = result.results.distinctBy { it.type to it.id },
                        prevKey = if (start == 1) null else start - 1,
                        nextKey = if (last) null else page + 1
                    )
                }
                page++
            }
            continuation = start to page
            LoadResult.Error(MorePages())
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            continuation = start to page
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Title>): Int? = null
}
