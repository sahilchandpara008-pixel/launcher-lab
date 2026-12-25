package com.reelhome.app.discovery

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateDpAsState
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
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ReelMark(39.dp)
                Column(Modifier.padding(start = 7.dp).weight(1f)) {
                    Text("ReelHome", style = MaterialTheme.typography.headlineMedium, color = CineTextPrimary)
                    Text(greeting(), style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                }
                if (state.isDemo) Capsule("Preview")
            }
        }

        when {
            state.loading -> {
                item { SkeletonBox(Modifier.padding(20.dp).fillMaxWidth().aspectRatio(1.02f)) }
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
                        // Keep the request attached to a measured row. A standalone empty
                        // lazy item can scroll out of composition before its ad arrives.
                        if (adsAllowed && policy.enabled && policy.nativeEnabled &&
                            policy.nativeEveryRows > 0 && (index + 1) % policy.nativeEveryRows == 0
                        ) {
                            NativeAdCard()
                        }
                    }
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
            if (!pager.isScrollInProgress && titles.size > 1) pager.animateScrollToPage((pager.currentPage + 1) % titles.size)
        }
    }
    Column {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 18.dp),
            pageSpacing = 10.dp
        ) { page ->
            val title = titles[page]
            Box(Modifier.fillMaxWidth().heightIn(max = 432.dp).aspectRatio(1.02f)
                .graphicsLayer {
                    val distance = kotlin.math.abs(pager.currentPage - page + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                    scaleY = 1f - .055f * distance
                    alpha = 1f - .24f * distance
                }
                .clip(RoundedCornerShape(26.dp))
                .border(1.dp, CineOutline, RoundedCornerShape(26.dp))
                .clickable(onClickLabel = "View details") { onOpen(title) }) {
                PosterImage(title, Modifier.fillMaxSize(), backdrop = true)
                ScrimBottom()
                Row(Modifier.padding(16.dp).background(CineBackground.copy(.84f), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(15.dp), tint = CineAccentSecondary)
                    Text("  Spotlight", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                    Text(title.name, style = MaterialTheme.typography.headlineLarge, color = Color.White,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (title.rating > 0) {
                            Icon(Icons.Rounded.Star, null, tint = CineGold, modifier = Modifier.size(16.dp))
                            Text(" %.1f   ".format(java.util.Locale.US, title.rating), color = CineGold,
                                style = MaterialTheme.typography.labelLarge)
                        }
                        Text(listOfNotNull(title.year?.toString(), title.type.label,
                            title.genreIds.take(2).joinToString(" · ") { Genres.name(it) }.ifBlank { null })
                            .joinToString("  ·  "), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                    Row(Modifier.padding(top = 16.dp).background(CineAction, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("View details", style = MaterialTheme.typography.labelLarge, color = CineBackground)
                        Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = CineBackground)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 13.dp), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
            repeat(titles.size) { i ->
                val width by animateDpAsState(if (i == pager.currentPage) 23.dp else 6.dp, label = "Slide position")
                Box(Modifier.size(width, 6.dp).clip(CircleShape)
                    .background(if (i == pager.currentPage) CineAccent else CineTextSecondary.copy(.35f)))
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

