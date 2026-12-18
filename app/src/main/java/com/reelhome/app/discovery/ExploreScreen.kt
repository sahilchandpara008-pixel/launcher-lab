package com.reelhome.app.discovery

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
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Explore",
                style = MaterialTheme.typography.headlineMedium,
                color = CineTextPrimary,
                modifier = Modifier.statusBarsPadding().padding(start = 20.dp, top = 12.dp)
            )
        }
        if (viewModel.isDemo) item(span = { GridItemSpan(maxLineSpan) }) { DemoBanner() }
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
    emptyText: String = "Nothing matches these filters. Try removing one."
) {
    val refresh = items.loadState.refresh
    when {
        refresh is LoadState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CineAccent)
            }
        }
        refresh is LoadState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
            ErrorState(message = refresh.error.message ?: "Couldn't load results.", onRetry = { items.retry() })
        }
        items.itemCount == 0 -> item(span = { GridItemSpan(maxLineSpan) }) {
            Text(emptyText, color = CineTextSecondary, modifier = Modifier.padding(24.dp))
        }
    }
    items(count = items.itemCount) { index ->
        val title = items[index]
        if (title != null) {
            Box(Modifier.padding(horizontal = if (index % 3 == 0) 0.dp else 0.dp)) {
                PosterCard(title = title, onClick = { onOpenTitle(title) }, width = 200.dp,
                    modifier = Modifier.padding(start = if (index % 3 == 0) 16.dp else 0.dp, end = if (index % 3 == 2) 16.dp else 0.dp))
            }
        }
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
            ErrorState(message = append.error.message ?: "Couldn't load more.", onRetry = { items.retry() })
        }
    }
}
