package com.reelhome.app.movies

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reelhome.app.core.model.Episode
import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.TitleDetails
import com.reelhome.app.data.catalog.CatalogRepository
import com.reelhome.app.data.library.InteractionKind
import com.reelhome.app.data.library.LibraryRepository
import com.reelhome.app.monetization.AdsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailsState(
    val loading: Boolean = true,
    val error: String? = null,
    val details: TitleDetails? = null,
    val selectedSeason: Int? = null,
    val episodes: List<Episode> = emptyList(),
    val episodesLoading: Boolean = false,
    val episodesError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    val ads: AdsManager
) : ViewModel() {

    private val type = MediaType.from(savedStateHandle.get<String>("type") ?: "movie")
    private val id = savedStateHandle.get<String>("id")?.toLongOrNull() ?: 0L
    private val key = "${type.path}:$id"

    private val _state = MutableStateFlow(DetailsState())
    val state: StateFlow<DetailsState> = _state.asStateFlow()

    val inWatchlist = library.isInWatchlist(key).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val reaction = library.reactionFor(key).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val watched = library.isWatched(key).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val isDemo = catalog.isDemo

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching { catalog.details(type, id) }
                .onSuccess { details ->
                    _state.update { it.copy(loading = false, details = details) }
                    library.record(details.title, InteractionKind.VIEWED)
                    details.seasons.firstOrNull()?.let { selectSeason(it.number) }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, error = e.message ?: "Couldn't load this title.") }
                }
        }
    }

    fun selectSeason(number: Int) {
        _state.update { it.copy(selectedSeason = number, episodesLoading = true, episodesError = null) }
        viewModelScope.launch {
            runCatching { catalog.episodes(id, number) }
                .onSuccess { list -> _state.update { it.copy(episodes = list, episodesLoading = false) } }
                .onFailure { e -> _state.update { it.copy(episodes = emptyList(), episodesLoading = false, episodesError = e.message) } }
        }
    }

    fun toggleWatchlist() {
        val title = _state.value.details?.title ?: return
        viewModelScope.launch {
            if (inWatchlist.value) library.removeFromWatchlist(title.key) else library.addToWatchlist(title)
        }
    }

    fun react(kind: InteractionKind) {
        val title = _state.value.details?.title ?: return
        viewModelScope.launch {
            if (reaction.value == kind) library.clearReaction(title) else library.record(title, kind)
        }
    }

    fun toggleWatched() {
        val title = _state.value.details?.title ?: return
        viewModelScope.launch {
            if (watched.value) library.unmarkWatched(title) else library.record(title, InteractionKind.WATCHED)
        }
    }
}
