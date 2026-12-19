package com.reelhome.app.designsystem.components

import com.reelhome.app.designsystem.theme.*
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.reelhome.app.core.model.Person
import com.reelhome.app.core.model.Title
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineSelectedBorder
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary

private val DemoPalettes = listOf(
    listOf(Color(0xFFFF515F), Color(0xFF6A1B3A)),
    listOf(Color(0xFF3D5AFE), Color(0xFF1A1A40)),
    listOf(Color(0xFF00BFA5), Color(0xFF0D3B36)),
    listOf(Color(0xFFFFAB40), Color(0xFF5D2E0A)),
    listOf(Color(0xFFAB47BC), Color(0xFF2A1033)),
    listOf(Color(0xFF26C6DA), Color(0xFF0B2E3A)),
    listOf(Color(0xFFEF5350), Color(0xFF2B0B0B)),
    listOf(Color(0xFF9CCC65), Color(0xFF1E2E0C))
)

/** Poster artwork, or a generated poster for demo titles that have no image. */
@Composable
fun PosterImage(title: Title, modifier: Modifier = Modifier, backdrop: Boolean = false) {
    val url = if (backdrop) title.backdropUrl ?: title.posterUrl else title.posterUrl
    Box(modifier = modifier.background(CineCard)) {
        var failed by remember(url) { mutableStateOf(false) }
        if (url != null && !failed) {
            AsyncImage(
                model = url,
                onError = { failed = true },
                contentDescription = title.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val palette = DemoPalettes[(if (title.demoPalette >= 0) title.demoPalette else title.id.toInt()).mod(DemoPalettes.size)]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(palette)),
                contentAlignment = Alignment.BottomStart
            ) {
                Text(
                    text = title.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (backdrop) 22.sp else 15.sp,
                    lineHeight = if (backdrop) 26.sp else 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

/** Poster card used in rows and grids. */
@Composable
fun PosterCard(
    title: Title,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 128.dp,
    selected: Boolean = false,
    showMeta: Boolean = true,
    badge: String? = null
) {
    val shape = RoundedCornerShape(16.dp)
    Column(modifier = modifier.width(width).clip(shape).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .then(if (selected) Modifier.border(3.dp, CineSelectedBorder, shape) else Modifier)
                .border(1.dp, CineOutline, shape)
        ) {
            PosterImage(title, Modifier.fillMaxSize())
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(CineSelectedBorder),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            if (badge != null) {
                Text(
                    text = badge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CineBackground.copy(alpha = .84f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        if (showMeta) {
            Spacer(Modifier.height(9.dp))
            Text(
                text = title.name,
                style = MaterialTheme.typography.labelLarge,
                color = CineTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title.year?.toString() ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = CineTextSecondary
                )
                if (title.rating > 0) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = CineGold, modifier = Modifier.size(12.dp))
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f", title.rating),
                        style = MaterialTheme.typography.labelMedium,
                        color = CineTextSecondary
                    )
                }
            }
        }
    }
}

/** Circular portrait, falling back to initials. */
@Composable
fun PersonAvatar(person: Person, size: Dp, modifier: Modifier = Modifier, selected: Boolean = false) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(CineAccent.copy(alpha = 0.7f), CineCard)))
            .then(if (selected) Modifier.border(3.dp, CineSelectedBorder, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (person.photoUrl != null) {
            AsyncImage(
                model = person.photoUrl,
                contentDescription = person.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = person.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString(""),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value / 3).sp
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 14.dp, top = 24.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(4.dp).height(19.dp).clip(CircleShape).background(CineAction))
        Spacer(Modifier.width(9.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = CineTextPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) { Text(action, color = CineAccent) }
        }
    }
}

/** Horizontal poster row with an optional per-item caption (e.g. a recommendation reason). */
@Composable
fun PosterRow(
    titles: List<Title>,
    onOpen: (Title) -> Unit,
    badgeFor: (Title) -> String? = { null }
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(titles, key = { it.key }) { title ->
            PosterCard(title = title, onClick = { onOpen(title) }, badge = badgeFor(title))
        }
    }
}

/** Pulsing placeholder block for loading states. */
@Composable
fun SkeletonBox(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "alpha"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CineCard.copy(alpha = alpha))
    )
}

@Composable
fun SkeletonRow() {
    Column(Modifier.padding(vertical = 8.dp)) {
        SkeletonBox(Modifier.padding(start = 20.dp).width(160.dp).height(20.dp))
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(start = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) { SkeletonBox(Modifier.width(116.dp).aspectRatio(2f / 3f)) }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ReelMark(56.dp)
        Spacer(Modifier.height(12.dp))
        Text("Can’t load this right now", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(friendlyError(message), style = MaterialTheme.typography.bodyMedium, color = CineTextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        CineSecondaryButton(text = "Try again", onClick = onRetry, modifier = Modifier.width(180.dp))
    }
}

/** Turns network and server errors into plain words; other messages pass through. */
fun friendlyError(message: String?): String {
    val m = message.orEmpty()
    val lower = m.lowercase()
    return when {
        m.isBlank() -> "Couldn't load this. Please try again."
        listOf("failed to connect", "unable to resolve host", "timeout", "timed out", "connection", "socket", "ssl", "network").any { it in lower } ->
            "Couldn't reach ReelHome. Check your internet connection and try again."
        Regex("""\bhttp \d{3}\b""").containsMatchIn(lower) || "port " in lower || "exception" in lower ->
            "Movies couldn't load right now. Please try again in a moment."
        else -> m
    }
}

/** Shown wherever demo content appears, so it is never mistaken for real listings. */
@Composable
fun DemoBanner(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Capsule("Preview")
        Spacer(Modifier.width(9.dp))
        Text("Sample titles", style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
    }
}

@Composable
fun BoxScope.ScrimBottom() {
    Box(
        Modifier
            .matchParentSize()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(.28f), CineBackground.copy(.97f))))
    )
}
