package com.reelhome.app.watchlist

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.library.LibraryRepository
import com.reelhome.app.designsystem.components.CineEmptyState
import com.reelhome.app.designsystem.components.PosterImage
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val library: LibraryRepository
) : ViewModel() {
    val titles: StateFlow<List<Title>?> = library.watchlist.map<List<Title>, List<Title>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun remove(title: Title) {
        viewModelScope.launch { library.removeFromWatchlist(title.key) }
    }
}

@Composable
fun WatchlistScreen(
    onOpenTitle: (Title) -> Unit,
    viewModel: WatchlistViewModel = hiltViewModel()
) {
    val titles by viewModel.titles.collectAsStateWithLifecycle()
    val list = titles ?: return

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PageHeading("Watchlist", Modifier.padding(horizontal = 18.dp), "${list.size} saved")
        if (list.isEmpty()) {
            CineEmptyState(
                title = "Your watchlist is empty",
                message = "Tap Watchlist on any title to save it here. It works offline too."
            )
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(list, key = { it.key }) { title ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .cinePanel()
                        .clickable { onOpenTitle(title) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PosterImage(title, Modifier.width(72.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title.type.label.uppercase(), fontSize = 10.sp, letterSpacing = 1.sp,
                            color = CineAccentSecondary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(title.name, style = MaterialTheme.typography.titleMedium, color = CineTextPrimary,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(title.year?.toString(), title.type.label,
                                title.genreIds.take(2).joinToString { Genres.name(it) }.ifBlank { null }).joinToString(" • "),
                            style = MaterialTheme.typography.labelMedium,
                            color = CineTextSecondary
                        )
                    }
                    IconButton(onClick = { viewModel.remove(title) }) {
                        Icon(Icons.Rounded.BookmarkRemove, contentDescription = "Remove ${title.name}", tint = CineTextSecondary)
                    }
                }
            }
        }
    }
}
