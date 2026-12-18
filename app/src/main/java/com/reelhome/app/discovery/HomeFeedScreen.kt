package com.reelhome.app.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.Title
import com.reelhome.app.designsystem.components.DemoBanner
import com.reelhome.app.designsystem.components.ErrorState
import com.reelhome.app.designsystem.components.PosterImage
import com.reelhome.app.designsystem.components.PosterRow
import com.reelhome.app.designsystem.components.ScrimBottom
import com.reelhome.app.designsystem.components.SectionHeader
import com.reelhome.app.designsystem.components.SkeletonBox
import com.reelhome.app.designsystem.components.SkeletonRow
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import com.reelhome.app.monetization.NativeAdCard
import java.time.LocalTime
import kotlinx.coroutines.delay

@Composable
fun HomeFeedScreen(
    onOpenTitle: (Title) -> Unit,
    viewModel: HomeFeedViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recent by viewModel.recentlyViewed.collectAsStateWithLifecycle()
    val adsAllowed by viewModel.adsAllowed.collectAsStateWithLifecycle()
    val policy by viewModel.adPolicy.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshRecommendations() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column(Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
                Text(greeting(), style = MaterialTheme.typography.headlineMedium, color = CineTextPrimary)
                Text("What are we watching tonight?", style = MaterialTheme.typography.bodyMedium, color = CineTextSecondary)
            }
        }
        if (state.isDemo) item { DemoBanner() }

        when {
            state.loading -> {
                item { SkeletonBox(Modifier.padding(20.dp).fillMaxWidth().aspectRatio(16f / 9f)) }
                items(3) { SkeletonRow() }
            }
            state.error != null && state.rows.isEmpty() -> item {
                ErrorState(message = state.error ?: "", onRetry = viewModel::load)
            }
            else -> {
                if (state.featured.isNotEmpty()) item { FeaturedCarousel(state.featured, onOpenTitle) }
                state.rows.forEachIndexed { index, row ->
                    item(key = "row_${row.key}") {
                        SectionHeader(row.label)
                        PosterRow(
                            titles = row.titles,
                            onOpen = onOpenTitle,
                            badgeFor = { t -> if (row.key == "recommended") row.reasons[t.key]?.let { shortReason(it) } else null }
                        )
                    }
                    val showAd = adsAllowed && policy.nativeEveryRows > 0 && (index + 1) % policy.nativeEveryRows == 0
                    if (showAd) item(key = "ad_$index") { NativeAdCard() }
                }
                if (recent.isNotEmpty()) item(key = "recent") {
                    SectionHeader("Recently viewed")
                    PosterRow(titles = recent, onOpen = onOpenTitle)
                }
                if (!state.isDemo) item { TmdbAttribution() }
            }
        }
    }
}

@Composable
private fun FeaturedCarousel(titles: List<Title>, onOpen: (Title) -> Unit) {
    val pager = rememberPagerState(pageCount = { titles.size })
    LaunchedEffect(titles) {
        while (true) {
            delay(5_000)
            if (titles.isNotEmpty()) pager.animateScrollToPage((pager.currentPage + 1) % titles.size)
        }
    }
    Column(Modifier.padding(top = 16.dp)) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp
        ) { page ->
            val title = titles[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onOpen(title) }
            ) {
                PosterImage(title, Modifier.fillMaxSize(), backdrop = true)
                ScrimBottom()
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(title.name, style = MaterialTheme.typography.titleLarge, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(title.year?.toString(), title.genreIds.take(2).joinToString(" · ") { Genres.name(it) }.ifBlank { null })
                            .joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(titles.size) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (i == pager.currentPage) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (i == pager.currentPage) CineAccent else CineTextSecondary.copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Composable
fun TmdbAttribution(modifier: Modifier = Modifier) {
    Text(
        "Movie data and images from TMDB. This product uses the TMDB API but is not endorsed or certified by TMDB. Streaming availability from JustWatch.",
        style = MaterialTheme.typography.labelMedium,
        color = CineTextSecondary,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 20.dp)
    )
}

private fun shortReason(reason: String): String = when {
    reason.startsWith("Because you like") -> "For you"
    reason.startsWith("Popular in your") -> "Your language"
    reason.startsWith("Featuring") -> "Your actors"
    reason.startsWith("Similar") -> "Like your favourites"
    reason.startsWith("Matches") -> "Your mood"
    else -> "Trending"
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Late-night pick?"
}

