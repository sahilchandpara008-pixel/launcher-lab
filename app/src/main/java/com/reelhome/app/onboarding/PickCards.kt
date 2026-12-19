package com.reelhome.app.onboarding

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.reelhome.app.core.model.Person
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.preferences.StepIds
import com.reelhome.app.designsystem.components.PosterImage

@Composable
internal fun Scene(number: Int, modifier: Modifier) {
    AsyncImage("file:///android_asset/reel/poster$number.webp", contentDescription = null,
        contentScale = ContentScale.Crop, modifier = modifier)
}

@Composable
private fun PickFrame(
    picked: Boolean, click: () -> Unit, modifier: Modifier, round: Boolean = false,
    body: @Composable BoxScope.(Float) -> Unit
) {
    val amount by animateFloatAsState(if (picked) 1f else 0f, tween(175), label = "Selected tint")
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val size by animateFloatAsState(if (pressed) .95f else 1f, spring(.55f, 560f), label = "Press")
    val shape = if (round) CircleShape else RoundedCornerShape(16.dp)
    Box(modifier.scale(size).shadow((amount * 8).dp, shape, ambientColor = Coral, spotColor = Coral)
        .clip(shape).background(Color(0xFF24212F))
        .border(if (picked) 2.dp else 1.dp, if (picked) Coral else Color.White.copy(.22f), shape)
        .semantics { selected = picked }
        .clickable(interactionSource = interaction, indication = null, onClick = click)) {
        body(amount)
    }
}

@Composable
internal fun MoviePick(t: Title, ticket: Boolean, picked: Boolean, click: () -> Unit) {
    Column {
        PickFrame(picked, click, Modifier.fillMaxWidth().aspectRatio(if (ticket) .62f else .68f)) { tint ->
            PosterImage(t, Modifier.matchParentSize())
            if (ticket || t.isDemo) {
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Transparent, Color.Black.copy(.92f)))))
                Column(Modifier.align(Alignment.BottomStart).padding(if (ticket) 12.dp else 7.dp)) {
                    Text(if (ticket) t.name else t.name.uppercase(), color = Color.White,
                        fontSize = if (ticket) 14.sp else 11.sp, lineHeight = if (ticket) 16.sp else 12.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Black)
                    if (ticket) Text("${t.year ?: ""}    ★  ${t.rating}", color = Color(0xFFFFDB94), fontSize = 12.sp)
                }
            }
            Box(Modifier.matchParentSize().background(Coral.copy(tint * .42f)))
            androidx.compose.animation.AnimatedVisibility(picked, Modifier.align(Alignment.Center),
                enter = scaleIn(spring(.48f, 470f), .55f) + fadeIn(), exit = scaleOut() + fadeOut()) {
                if (ticket) {
                    Text("▣  ADMIT ONE", color = Color.White, fontSize = 12.sp, letterSpacing = 1.sp,
                        fontWeight = FontWeight.Black, modifier = Modifier.rotate(-8f)
                            .background(Coral, RoundedCornerShape(6.dp)).border(2.dp, Color.White, RoundedCornerShape(6.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp))
                } else Icon(Icons.Rounded.Favorite, "Favourite", Modifier.size(32.dp), tint = Color.White)
            }
        }
        if (!ticket) Text(t.name, color = Color.White, fontSize = 12.sp, lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
internal fun PersonPick(p: Person, picked: Boolean, click: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 5.dp)) {
            PickFrame(picked, click, Modifier.fillMaxWidth().aspectRatio(1f), round = true) { tint ->
                Icon(Icons.Rounded.PersonOutline, p.name, Modifier.align(Alignment.Center).size(34.dp), tint = Soft)
                if (p.photoUrl != null) AsyncImage(p.photoUrl, p.name, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                Box(Modifier.matchParentSize().background(Coral.copy(tint * .46f)))
            }
            if (picked) CheckDot(Modifier.align(Alignment.BottomEnd))
        }
        Text(p.name, color = Color.White, fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp))
    }
}

@Composable
private fun CheckDot(modifier: Modifier) {
    Icon(Icons.Rounded.Check, "Selected", modifier.size(19.dp).background(Color.White, CircleShape)
        .padding(3.dp), tint = Coral)
}

private val symbols = listOf(Icons.Rounded.Favorite, Icons.Rounded.ThumbUp, Icons.Rounded.Star,
    Icons.Rounded.Shuffle, Icons.Rounded.Search, Icons.Rounded.Groups, Icons.Rounded.Home, Icons.Rounded.Bolt)

@Composable
internal fun OptionPick(step: OnboardingStep, o: StepOption, i: Int, picked: Boolean, click: () -> Unit) {
    val kind = step.kind
    val row = kind == StepKind.OPTIONS
    val lang = kind == StepKind.LANGUAGE_GRID
    val country = kind == StepKind.COUNTRY_GRID
    val genre = step.id == StepIds.GENRES
    val era = kind == StepKind.DECADES
    val height = LocalConfiguration.current.screenHeightDp
    val minHeight = when {
        lang -> 69
        country -> 95
        era -> 98
        genre -> 86
        row -> ((height - 330) / step.options.size).coerceIn(100, 186)
        kind == StepKind.NOTIFICATIONS -> 132
        kind == StepKind.TAGS -> 122
        else -> ((height - 318) / 3).coerceIn(150, 204)
    }
    val icon = when (step.id) {
        StepIds.FORMAT -> listOf(Icons.Rounded.Movie, Icons.Rounded.Tv, Icons.Rounded.LocalMovies)[i]
        StepIds.NOTIFICATIONS -> listOf(Icons.Rounded.NewReleases, Icons.AutoMirrored.Rounded.TrendingUp,
            Icons.Rounded.LiveTv, Icons.Rounded.AutoAwesome)[i]
        StepIds.MOOD -> listOf(Icons.Rounded.Mood, Icons.Rounded.Bolt, Icons.Rounded.WaterDrop,
            Icons.Rounded.Psychology, Icons.Rounded.Weekend, Icons.Rounded.DarkMode)[i]
        StepIds.AUDIO -> listOf(Icons.Rounded.Subtitles, Icons.Rounded.RecordVoiceOver,
            Icons.Rounded.GraphicEq, Icons.Rounded.Shuffle)[i]
        StepIds.COMPANY -> listOf(Icons.Rounded.Person, Icons.Rounded.Favorite, Icons.Rounded.Home, Icons.Rounded.Groups)[i]
        StepIds.WATCH_TIME -> listOf(Icons.Rounded.WbSunny, Icons.Rounded.DirectionsBus, Icons.Rounded.WbTwilight,
            Icons.Rounded.DarkMode, Icons.Rounded.Weekend, Icons.Rounded.Shuffle)[i]
        else -> symbols[i % symbols.size]
    }
    PickFrame(picked, click, Modifier.fillMaxWidth().heightIn(min = minHeight.dp)) { tint ->
        o.art?.let { Scene(it, Modifier.matchParentSize().alpha(.74f + tint * .26f)) }
        val overlay = if (row || era) Brush.horizontalGradient(listOf(Ink.copy(.82f), Ink.copy(.2f)))
            else Brush.verticalGradient(listOf(Ink.copy(.18f), Ink.copy(.88f)))
        if (o.art != null) Box(Modifier.matchParentSize().background(overlay))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            Coral.copy(tint * if (o.art == null) .42f else .12f), Coral.copy(tint * .74f)))))
        if (lang || country) {
            Column(Modifier.align(Alignment.Center).padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (country) o.emoji.orEmpty() else o.sub.orEmpty(), color = Color.White,
                    fontSize = if (country) 26.sp else 17.sp, fontWeight = FontWeight.ExtraBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (country || o.label != o.sub) Text(o.label, color = Color.White, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
            }
        } else {
            val side = row || genre
            if (!era) Icon(icon, null, tint = Color.White, modifier = Modifier
                .align(if (side) Alignment.CenterStart else Alignment.TopStart).padding(10.dp)
                .size(if (genre) 27.dp else 33.dp)
                .background(if (picked) Coral else Ink.copy(.53f), CircleShape)
                .border(1.dp, Color.White.copy(.27f), CircleShape).padding(7.dp))
            Column(Modifier.align(if (side || era) Alignment.CenterStart else Alignment.BottomStart)
                .padding(start = if (genre) 42.dp else if (row) 54.dp else 12.dp,
                    end = if (side) 28.dp else 9.dp, top = if (side || era) 12.dp else 50.dp, bottom = 12.dp)) {
                Text(if (era && o.label.endsWith("s")) "’" + o.label.takeLast(3) else o.label,
                    color = if (era) listOf(Color(0xFFCCA9FF), Color(0xFFFFC1AE), Color(0xFF84FFF0),
                        Color(0xFFFF9BDE), Color(0xFFFFDC9B), Color.White)[i] else Color.White,
                    fontSize = if (era) 30.sp else if (row) 17.sp else 15.sp,
                    lineHeight = if (era) 34.sp else 18.sp,
                    fontStyle = if (era) androidx.compose.ui.text.font.FontStyle.Italic else null,
                    fontWeight = FontWeight.ExtraBold)
                o.sub?.let { Text(it, color = Color.White, fontSize = 12.sp, lineHeight = 15.sp) }
            }
        }
        if (picked) CheckDot(Modifier.align(if (row || genre) Alignment.CenterEnd else Alignment.TopEnd)
            .padding(if (lang || country) 4.dp else 9.dp))
    }
}
