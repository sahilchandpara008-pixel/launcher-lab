package com.reelhome.app.onboarding

import androidx.compose.ui.draw.clip
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reelhome.app.data.preferences.StepIds

internal val Coral = CineAccent
internal val Ink = CineBackground
internal val Soft = Color(0xFFE3DFEA)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onExit: () -> Unit,
    onSkipSetup: (() -> Unit)? = null,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var skipDialog by rememberSaveable { mutableStateOf(false) }
    var busy by remember(state.index) { mutableStateOf(false) }
    BackHandler { if (!viewModel.back()) onExit() }
    if (skipDialog && onSkipSetup != null) {
        AlertDialog(
            onDismissRequest = { skipDialog = false },
            title = { Text("Finish setup later?") },
            text = { Text("Your picks stay on this phone. You can return from your profile.") },
            confirmButton = { TextButton(onClick = onSkipSetup) { Text("Skip setup") } },
            dismissButton = { TextButton(onClick = { skipDialog = false }) { Text("Keep going") } }
        )
    }
    Column(Modifier.fillMaxSize().background(CineBackdrop).systemBarsPadding()) {
        if (!state.ready) return@Column
        if (state.index == 0 && onSkipSetup != null) com.reelhome.app.analytics.MeasurementChoice()
        ChapterProgress(state.chapter, state.chapterProgress,
            if (onSkipSetup == null) null else ({ skipDialog = true }))
        Box(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = state,
                contentKey = { it.index },
                transitionSpec = {
                    val sign = if (targetState.index > initialState.index) 1 else -1
                    (fadeIn(tween(220, 65)) + slideInHorizontally(tween(270)) { sign * it / 5 })
                        .togetherWith(fadeOut(tween(130)) + slideOutHorizontally(tween(170)) { -sign * it / 6 })
                },
                label = "Question"
            ) { page ->
                QuestionGrid(page, viewModel) { state.index == page.index && !busy }
            }
            Box(Modifier.fillMaxWidth().height(22.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Ink))))
        }
        SetupButton("Next", state.canContinue && !busy) {
            if (!busy && state.index == viewModel.state.value.index) {
                busy = true
                viewModel.next {
                    busy = false
                    onFinished()
                }
            }
        }
    }
}

@Composable
private fun QuestionGrid(s: OnboardingUiState, model: OnboardingViewModel, active: () -> Boolean) {
    val step = s.step ?: return
    val columns = when (step.kind) {
        StepKind.OPTIONS -> 1
        StepKind.POSTER_GRID, StepKind.PERSON_GRID, StepKind.LANGUAGE_GRID, StepKind.COUNTRY_GRID -> 3
        else -> 2
    }
    val hero = when (step.id) {
        StepIds.LANGUAGES -> 2
        StepIds.COUNTRIES -> 23
        StepIds.ERA -> 27
        else -> null
    }
    val loading = when (step.kind) {
        StepKind.PERSON_GRID -> s.peopleLoading
        StepKind.POSTER_GRID, StepKind.COMPARISON -> s.loading
        else -> false
    }
    val titles = remember(s.titles, s.index, s.answers[StepIds.GENRES], s.answers[StepIds.COMPARE_1]) { s.cardTitles }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(19.dp, 8.dp, 19.dp, 28.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(bottom = 4.dp)) {
                Box {
                    if (hero != null) {
                        Scene(hero, Modifier.fillMaxWidth().height(120.dp))
                        Box(Modifier.fillMaxWidth().height(120.dp)
                            .background(Brush.verticalGradient(listOf(Ink, Ink.copy(.25f), Ink))))
                    }
                    Text(step.question, color = Color.White, fontSize = 24.sp, lineHeight = 28.sp,
                        fontWeight = FontWeight.ExtraBold, letterSpacing = (-.6).sp,
                        modifier = Modifier.align(Alignment.BottomStart)
                            .padding(top = if (step.kind == StepKind.NOTIFICATIONS) 52.dp else 6.dp))
                }
                Text(step.supporting, color = Soft, fontSize = 13.sp, lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (loading || s.catalogueMissing) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                if (loading) LinearProgressIndicator(color = Coral, trackColor = Color.White.copy(.1f))
                else Column {
                    Text("Couldn’t load enough choices. You can continue and add favourites later from your profile.",
                        color = Soft, fontSize = 14.sp)
                    TextButton(onClick = { if (active()) model.loadCatalog() }) { Text("Try again", color = Coral) }
                }
            }
        }
        when (step.kind) {
            StepKind.POSTER_GRID, StepKind.COMPARISON -> itemsIndexed(titles, key = { _, t -> t.key }) { i, t ->
                Reveal(i) {
                    val ticket = step.kind == StepKind.COMPARISON
                    MoviePick(t, ticket, t.key in s.selected) {
                        if (active()) {
                            if (ticket) model.choose(t) else model.toggleTitle(t)
                        }
                    }
                }
            }
            StepKind.PERSON_GRID -> itemsIndexed(s.people, key = { _, p -> p.id }) { i, person ->
                Reveal(i) {
                    PersonPick(person, person.id.toString() in s.selected) {
                        if (active()) model.togglePerson(person)
                    }
                }
            }
            else -> itemsIndexed(step.options, key = { _, o -> o.id }, span = { i, _ ->
                GridItemSpan(if (columns == 2 && i == step.options.lastIndex && i % 2 == 0) 2 else 1)
            }) { i, option ->
                Reveal(i) {
                    OptionPick(step, option, i, option.id in s.selected) {
                        if (active()) model.toggleOption(option.id)
                    }
                }
            }
        }
        if (step.kind == StepKind.NOTIFICATIONS) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("These preferences stay on your phone. Choosing them here won’t turn on notifications.",
                    color = Soft, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun Reveal(index: Int, body: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(240, index.coerceAtMost(9) * 36)) }
    Box(Modifier.graphicsLayer {
        alpha = progress.value
        translationY = 16.dp.toPx() * (1f - progress.value)
    }) { body() }
}

@Composable
internal fun ChapterProgress(chapter: Int, progress: Float, onSkip: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 46.dp)) {
            Icon(listOf(Icons.Rounded.Movie, Icons.Rounded.Public, Icons.Rounded.Style, Icons.Rounded.Person)[chapter],
                null, tint = Ink, modifier = Modifier.size(34.dp).background(CineAction, CircleShape).padding(8.dp))
            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                Text(OnboardingSteps.chapterNames[chapter], color = Color.White, fontWeight = FontWeight.Bold,
                    fontSize = 14.sp, lineHeight = 16.sp)
                Text("Chapter ${chapter + 1} of 4", color = Soft, fontSize = 11.sp, lineHeight = 14.sp)
            }
            if (onSkip != null) TextButton(onClick = onSkip) { Text("Skip", color = Soft, fontSize = 12.sp) }
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(4) { i ->
                val fill by animateFloatAsState(when {
                    i < chapter -> 1f
                    i == chapter -> progress
                    else -> 0f
                }, tween(350), label = "Chapter fill")
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(Color.White.copy(.16f))) {
                    Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Coral, Color(0xFFFF9C88), Color.White))))
                }
            }
        }
    }
}

@Composable
internal fun SetupButton(label: String, enabled: Boolean = true, sparkle: Boolean = false,
                         arrow: Boolean = false, onClick: () -> Unit) {
    val glow by animateFloatAsState(if (enabled) 1f else .38f, tween(180), label = "Button glow")
    val shape = RoundedCornerShape(17.dp)
    Box(Modifier.padding(horizontal = 19.dp, vertical = 12.dp).fillMaxWidth().heightIn(min = 56.dp)
        .alpha(glow).shadow(19.dp, shape, ambientColor = Coral, spotColor = Coral)
        .clip(shape).background(CineAction)
        .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (sparkle) Icon(Icons.Rounded.AutoAwesome, null, Modifier.padding(end = 9.dp).size(19.dp), tint = Ink)
            Text(label, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        if (arrow) Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Coral,
            modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp).size(40.dp)
                .background(Color.White, CircleShape).padding(9.dp))
    }
}
