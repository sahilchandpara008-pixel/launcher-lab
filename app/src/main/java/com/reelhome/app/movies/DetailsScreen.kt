package com.reelhome.app.movies

import com.reelhome.app.monetization.NativeAdCard
import com.reelhome.app.monetization.NativePlacement

import com.reelhome.app.analytics.Action as CampaignAction
import com.reelhome.app.analytics.Campaign

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.reelhome.app.core.findActivity
import com.reelhome.app.core.formatRuntime
import com.reelhome.app.core.model.Languages
import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.ProviderAvailability
import com.reelhome.app.core.model.Title
import com.reelhome.app.core.model.TitleDetails
import com.reelhome.app.core.openUrl
import com.reelhome.app.core.shareTitle
import com.reelhome.app.data.library.InteractionKind
import com.reelhome.app.designsystem.components.CinePrimaryButton
import com.reelhome.app.designsystem.components.DemoBanner
import com.reelhome.app.designsystem.components.ErrorState
import com.reelhome.app.designsystem.components.PersonAvatar
import com.reelhome.app.designsystem.components.PosterImage
import com.reelhome.app.designsystem.components.PosterRow
import com.reelhome.app.designsystem.components.ScrimBottom
import com.reelhome.app.designsystem.components.SectionHeader
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineBackground
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary

@Composable
fun DetailsScreen(
    onBack: () -> Unit,
    onOpenTitle: (Title) -> Unit,
    viewModel: DetailsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val adsAllowed by viewModel.ads.adsAllowed.collectAsStateWithLifecycle()
    val policy by viewModel.ads.policy.collectAsStateWithLifecycle()
    val inWatchlist by viewModel.inWatchlist.collectAsStateWithLifecycle()
    val reaction by viewModel.reaction.collectAsStateWithLifecycle()
    val watched by viewModel.watched.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Leaving a title page is a natural break; the ads manager decides if an ad is due.
    val leave: () -> Unit = {
        val activity = context.findActivity()
        if (activity != null) viewModel.ads.onDetailsClosed(activity, onBack) else onBack()
    }
    BackHandler(onBack = leave)

    Box(Modifier.fillMaxSize().background(CineBackground)) {
        when {
            state.loading -> CircularProgressIndicator(color = CineAccent, modifier = Modifier.align(Alignment.Center))
            state.details == null -> ErrorState(
                message = state.error ?: "Couldn't load this title.",
                onRetry = viewModel::load,
                modifier = Modifier.align(Alignment.Center)
            )
            else -> DetailsContent(
                details = state.details!!,
                state = state,
                isDemo = viewModel.isDemo,
                showNative = adsAllowed && policy.enabled && policy.detailsEnabled,
                inWatchlist = inWatchlist,
                reaction = reaction,
                watched = watched,
                onToggleWatchlist = viewModel::toggleWatchlist,
                onReact = viewModel::react,
                onToggleWatched = viewModel::toggleWatched,
                onSelectSeason = viewModel::selectSeason,
                onOpenTitle = onOpenTitle
            )
        }
        IconButton(
            onClick = leave,
            modifier = Modifier
                .statusBarsPadding()
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsContent(
    details: TitleDetails,
    state: DetailsState,
    isDemo: Boolean,
    showNative: Boolean,
    inWatchlist: Boolean,
    reaction: InteractionKind?,
    watched: Boolean,
    onToggleWatchlist: () -> Unit,
    onReact: (InteractionKind) -> Unit,
    onToggleWatched: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    onOpenTitle: (Title) -> Unit
) {
    val title = details.title
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Box(Modifier.fillMaxWidth().heightIn(min = 368.dp)) {
                PosterImage(title, Modifier.matchParentSize(), backdrop = true)
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                    CineBackground.copy(.47f), Color.Transparent, CineBackground.copy(.72f), CineBackground))))
                Row(Modifier.align(Alignment.BottomStart).statusBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 145.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.Bottom) {
                    PosterImage(title, Modifier.width(97.dp).aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(15.dp)).border(1.dp, Color.White.copy(.26f), RoundedCornerShape(15.dp)))
                    Spacer(Modifier.width(15.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title.type.label.uppercase(), color = CineAccentSecondary, fontWeight = FontWeight.Black,
                            fontSize = 11.sp, letterSpacing = 1.4.sp)
                        Text(title.name, style = MaterialTheme.typography.headlineMedium, color = CineTextPrimary)
                        val meta = listOfNotNull(title.year?.toString(), formatRuntime(details.runtimeMinutes),
                            title.language.takeIf { it.isNotBlank() }?.let { Languages.name(it) }).joinToString("  ·  ")
                        Text(meta, style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                        if (title.rating > 0) {
                            Row(Modifier.padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, null, tint = CineGold, modifier = Modifier.size(17.dp))
                                Text(" %.1f".format(java.util.Locale.US, title.rating),
                                    style = MaterialTheme.typography.labelLarge, color = CineGold)
                                if (title.voteCount > 0) Text("   ${title.voteCount} votes",
                                    color = CineTextSecondary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
        item {
            Column {
                if (isDemo) DemoBanner()
                if (details.genres.isNotEmpty()) {
                    FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        details.genres.forEach { genre ->
                            Text(genre.name, style = MaterialTheme.typography.labelMedium, color = CineTextPrimary,
                                modifier = Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(50)).background(CineCard)
                                    .padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (details.trailerUrl != null) {
                    CinePrimaryButton(
                        text = "Watch trailer",
                        onClick = { Campaign.record(CampaignAction.TRAILER); context.openUrl(details.trailerUrl) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).cinePanel().horizontalScroll(rememberScrollState()).padding(5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ActionButton(if (inWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        if (inWatchlist) "Saved" else "Watchlist", inWatchlist, onToggleWatchlist)
                    ActionButton(Icons.Rounded.ThumbUp, "Like", reaction == InteractionKind.LIKED) { onReact(InteractionKind.LIKED) }
                    ActionButton(Icons.Rounded.ThumbDown, "Dislike", reaction == InteractionKind.DISLIKED) { onReact(InteractionKind.DISLIKED) }
                    ActionButton(if (watched) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                        "Watched", watched, onToggleWatched)
                    ActionButton(Icons.Rounded.Share, "Share", false) { Campaign.record(CampaignAction.SHARE); context.shareTitle(title) }
                }
                if (title.overview.isNotBlank()) {
                    SectionHeader("Story")
                    Text(
                        title.overview,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CineTextSecondary,
                        maxLines = if (expanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 18.dp).clickable { expanded = !expanded }
                    )
                }
                if (showNative) NativeAdCard(placement = NativePlacement.DETAILS)
            }
        }
        if (details.directors.isNotEmpty()) item {
            val label = if (title.type == MediaType.TV) "Created by" else "Directed by"
            Text("$label ${details.directors.joinToString { it.name }}", style = MaterialTheme.typography.titleMedium,
                color = CineTextPrimary, modifier = Modifier.padding(horizontal = 20.dp))
        }
        if (details.cast.isNotEmpty()) item {
            SectionHeader("Cast")
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(details.cast, key = { it.id }) { person ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(84.dp)) {
                        PersonAvatar(person, size = 72.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(person.name, style = MaterialTheme.typography.labelLarge, color = CineTextPrimary, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                        if (person.role.isNotBlank()) {
                            Text(person.role, style = MaterialTheme.typography.labelMedium, color = CineTextSecondary, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        item { WhereToWatch(details.providers, isDemo) }
        if (details.seasons.isNotEmpty()) item {
            SeasonsSection(details, state, onSelectSeason)
        }
        if (details.similar.isNotEmpty()) item {
            SectionHeader("Similar titles")
            PosterRow(details.similar, onOpenTitle)
        }
        if (details.recommended.isNotEmpty()) item {
            SectionHeader("Recommended")
            PosterRow(details.recommended, onOpenTitle)
        }
    }
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (active) CineAccent.copy(.14f) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 7.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) CineAccent else CineTextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) CineAccent else CineTextSecondary)
    }
}

@Composable
private fun WhereToWatch(providers: ProviderAvailability?, isDemo: Boolean) {
    val context = LocalContext.current
    SectionHeader("Where to watch")
    if (providers == null || providers.isEmpty) {
        Text(
            "Not available to stream in India right now.",
            style = MaterialTheme.typography.bodyMedium,
            color = CineTextSecondary,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        return
    }
    Column(Modifier.padding(horizontal = 20.dp)) {
        providers.groups.forEach { (kind, list) ->
            Text(kind.label, style = MaterialTheme.typography.labelLarge, color = CineTextSecondary,
                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { "${kind.name}_${it.id}" }) { provider ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable(enabled = providers.link != null) { providers.link?.let { Campaign.record(CampaignAction.PROVIDER); context.openUrl(it) } }
                    ) {
                        Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(CineCard), contentAlignment = Alignment.Center) {
                            if (provider.logoUrl != null) {
                                AsyncImage(model = provider.logoUrl, contentDescription = provider.name, modifier = Modifier.fillMaxSize())
                            } else {
                                Text(provider.name.take(2), color = CineTextPrimary)
                            }
                        }
                        Text(provider.name, style = MaterialTheme.typography.labelMedium, color = CineTextPrimary, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Text(
            if (isDemo) "Demo platforms are examples, not real services."
            else "Availability from JustWatch via TMDB. Tap a platform to see watch options.",
            style = MaterialTheme.typography.labelMedium,
            color = CineTextSecondary,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

@Composable
private fun SeasonsSection(details: TitleDetails, state: DetailsState, onSelectSeason: (Int) -> Unit) {
    SectionHeader("Episodes")
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(details.seasons, key = { it.number }) { season ->
            val selected = season.number == state.selectedSeason
            Text(
                season.name.ifBlank { "Season ${season.number}" },
                color = if (selected) CineBackground else CineTextPrimary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) CineAccent else CineCard)
                    .clickable { onSelectSeason(season.number) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    when {
        state.episodesLoading -> CircularProgressIndicator(color = CineAccent, modifier = Modifier.padding(20.dp))
        state.episodesError != null -> Text("Couldn't load episodes.", color = CineTextSecondary, modifier = Modifier.padding(20.dp))
        else -> Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.episodes.take(40).forEach { episode ->
                Row {
                    Box(Modifier.width(124.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(CineCard),
                        contentAlignment = Alignment.Center) {
                        if (episode.stillUrl != null) {
                            AsyncImage(model = episode.stillUrl, contentDescription = episode.name, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CineTextSecondary)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${episode.number}. ${episode.name}", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(formatRuntime(episode.runtimeMinutes), episode.airDate).joinToString(" • "),
                            style = MaterialTheme.typography.labelMedium, color = CineTextSecondary
                        )
                        if (episode.overview.isNotBlank()) {
                            Text(episode.overview, style = MaterialTheme.typography.bodyMedium, color = CineTextSecondary,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
