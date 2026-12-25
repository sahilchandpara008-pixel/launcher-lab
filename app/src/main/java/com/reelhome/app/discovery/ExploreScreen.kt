package com.reelhome.app.discovery

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.reelhome.app.core.model.CatalogFilters
import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.Provider
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.catalog.CatalogRepository
import com.reelhome.app.designsystem.components.DemoBanner
import com.reelhome.app.designsystem.components.ErrorState
import com.reelhome.app.designsystem.components.PosterCard
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import com.reelhome.app.search.CatalogPagingSource
import com.reelhome.app.search.FilterPanel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val catalog: CatalogRepository
) : ViewModel() {

    private val _filters = MutableStateFlow(CatalogFilters(type = MediaType.MOVIE))
    val filters: StateFlow<CatalogFilters> = _filters.asStateFlow()

    private val _providers = MutableStateFlow<List<Provider>>(emptyList())
    val providers: StateFlow<List<Provider>> = _providers.asStateFlow()

    val isDemo = catalog.isDemo

    @OptIn(ExperimentalCoroutinesApi::class)
    val results: Flow<PagingData<Title>> = _filters.flatMapLatest { filters ->
        Pager(PagingConfig(pageSize = 20, enablePlaceholders = false)) {
            CatalogPagingSource { page -> catalog.discover(filters, page) }
        }.flow
    }.cachedIn(viewModelScope)

    init {
        viewModelScope.launch { _providers.value = runCatching { catalog.providers() }.getOrDefault(emptyList()) }
    }

    fun setFilters(filters: CatalogFilters) {
        _filters.value = filters
    }
}

@Composable
fun ExploreScreen(
    onOpenTitle: (Title) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel()
) {
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val items = viewModel.results.collectAsLazyPagingItems()

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            PageHeading("Explore", Modifier.statusBarsPadding().padding(horizontal = 18.dp),
                if (viewModel.isDemo) "Preview" else null)
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            FilterPanel(filters = filters, providers = providers, onChange = viewModel::setFilters)
        }
        pagedTitles(items, onOpenTitle)
    }
}

/** Shared by Explore and Search: paged poster grid with loading, empty and error states. */
fun androidx.compose.foundation.lazy.grid.LazyGridScope.pagedTitles(
    items: LazyPagingItems<Title>,
    onOpenTitle: (Title) -> Unit,
    emptyText: String = "Nothing matches these filters. Try removing one.",
    searchAdAfter: Int? = null
) {
    val refresh = items.loadState.refresh
    when {
        refresh is LoadState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CineAccent)
            }
        }
        refresh is LoadState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
            PageRetry(refresh.error) { items.retry() }
        }
        items.itemCount == 0 -> item(span = { GridItemSpan(maxLineSpan) }) {
            Text(emptyText, color = CineTextSecondary, modifier = Modifier.padding(24.dp))
        }
    }
    fun posters(start: Int, count: Int) = items(count = count) { offset ->
        val index = start + offset
        val title = items[index]
        if (title != null) {
            val column = index % 3
            PosterCard(title = title, onClick = { onOpenTitle(title) }, width = 200.dp,
                modifier = Modifier.padding(start = (16 - column * 5).dp, end = (6 + column * 5).dp))
        }
    }
    if (searchAdAfter != null && items.itemCount >= searchAdAfter && refresh is LoadState.NotLoading) {
        posters(0, searchAdAfter)
        item(key = "search-ad", span = { GridItemSpan(maxLineSpan) }) {
            com.reelhome.app.monetization.NativeAdCard(
                placement = com.reelhome.app.monetization.NativePlacement.SEARCH
            )
        }
        posters(searchAdAfter, items.itemCount - searchAdAfter)
    } else {
        posters(0, items.itemCount)
    }
    if (items.loadState.append is LoadState.Loading) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CineAccent)
            }
        }
    }
    val append = items.loadState.append
    if (append is LoadState.Error) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            PageRetry(append.error) { items.retry() }
        }
    }
}

@Composable
private fun PageRetry(error: Throwable, retry: () -> Unit) {
    if (error is com.reelhome.app.search.MorePages) {
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            androidx.compose.material3.TextButton(onClick = retry) {
                Text("Search more results", color = CineAccent)
            }
        }
    } else {
        ErrorState(message = "Couldn’t load results. Check your connection and try again.", onRetry = retry)
    }
}
