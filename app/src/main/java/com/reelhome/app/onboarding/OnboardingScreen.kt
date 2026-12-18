package com.reelhome.app.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reelhome.app.core.model.Person
import com.reelhome.app.core.model.Title
import com.reelhome.app.designsystem.components.CineGradientBackground
import com.reelhome.app.designsystem.components.CinePrimaryButton
import com.reelhome.app.designsystem.components.DemoBanner
import com.reelhome.app.designsystem.components.ErrorState
import com.reelhome.app.designsystem.components.PersonAvatar
import com.reelhome.app.designsystem.components.PosterCard
import com.reelhome.app.designsystem.components.PosterImage
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineSelectedBorder
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary

/** Renders whichever quiz step is current. [onExit] leaves from the first step. */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onExit: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val step = state.step ?: return
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.applyNotificationChoice(granted)
        viewModel.next(onFinished)
    }

    fun goNext() {
        if (step.kind == StepKind.NOTIFICATIONS) {
            val wantsAlerts = state.selected.isNotEmpty()
            val needsPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (wantsAlerts && needsPrompt) {
                // Only asked because the person explicitly chose alerts.
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
            viewModel.applyNotificationChoice(permissionGranted = wantsAlerts)
        }
        viewModel.next(onFinished)
    }

    BackHandler { if (!viewModel.back()) onExit() }

    CineGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // Top bar: back, section, progress, skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (!viewModel.back()) onExit() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CineTextPrimary)
                }
                Text(
                    text = step.section.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = CineAccent,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${state.index + 1} / ${state.steps.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CineTextSecondary
                )
                TextButton(onClick = { viewModel.skip(onFinished) }) {
                    Text("Skip", color = CineTextSecondary)
                }
            }
            LinearProgressIndicator(
                progress = { state.progress },
                color = CineAccent,
                trackColor = CineCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )

            AnimatedContent(
                targetState = state.index,
                transitionSpec = { (slideInHorizontally { it / 4 } + fadeIn()) togetherWith fadeOut() },
                label = "step",
                modifier = Modifier.weight(1f)
            ) { _ ->
                Column(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(step.question, style = MaterialTheme.typography.headlineMedium, color = CineTextPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(step.supporting, style = MaterialTheme.typography.bodyMedium, color = CineTextSecondary)
                    }
                    if (state.isDemo && step.kind in setOf(StepKind.POSTER_GRID, StepKind.PERSON_GRID, StepKind.COMPARISON)) {
                        DemoBanner()
                    }
                    StepBody(state, step, viewModel, onFinished)
                }
            }

            if (step.kind != StepKind.COMPARISON) {
                val needed = step.min - state.selected.size
                CinePrimaryButton(
                    text = when {
                        needed > 0 -> "Pick $needed more"
                        state.index == state.steps.lastIndex -> "See my taste profile"
                        else -> "Next"
                    },
                    onClick = { goNext() },
                    enabled = state.canContinue,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun StepBody(
    state: OnboardingUiState,
    step: OnboardingStep,
    viewModel: OnboardingViewModel,
    onFinished: () -> Unit
) {
    val needsCatalog = step.kind in setOf(StepKind.POSTER_GRID, StepKind.PERSON_GRID, StepKind.COMPARISON)
    if (needsCatalog && state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = CineAccent)
        }
        return
    }
    if (needsCatalog && state.loadError != null && state.titles.isEmpty()) {
        ErrorState(message = state.loadError, onRetry = viewModel::loadCatalog)
        return
    }

    when (step.kind) {
        StepKind.POSTER_GRID -> PosterGrid(viewModel.gridTitles(), state.selected, viewModel::toggleTitle)
        StepKind.PERSON_GRID -> PersonGrid(viewModel.people(), state.selected, viewModel::togglePerson)
        StepKind.COMPARISON -> Comparison(viewModel.comparisonPairs(), state.comparisonRound, viewModel::choose) {
            viewModel.skip(onFinished)
        }
        StepKind.ILLUSTRATED_GRID -> OptionGrid(step, state.selected, columns = 2, tall = true, onToggle = viewModel::toggleOption)
        StepKind.LANGUAGE_GRID -> OptionGrid(step, state.selected, columns = 3, tall = false, onToggle = viewModel::toggleOption)
        StepKind.COUNTRY_GRID -> OptionGrid(step, state.selected, columns = 3, tall = false, onToggle = viewModel::toggleOption)
        StepKind.OPTIONS, StepKind.NOTIFICATIONS -> OptionList(step, state.selected, viewModel::toggleOption)
    }
}

@Composable
private fun PosterGrid(titles: List<Title>, selected: List<String>, onToggle: (Title) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(titles, key = { it.key }) { title ->
            val isSelected = title.key in selected
            val scale by animateFloatAsState(if (isSelected) 0.95f else 1f, spring(dampingRatio = 0.5f), label = "pick")
            PosterCard(
                title = title,
                onClick = { onToggle(title) },
                selected = isSelected,
                width = 200.dp,
                modifier = Modifier.scale(scale)
            )
        }
    }
}

@Composable
private fun PersonGrid(people: List<Person>, selected: List<String>, onToggle: (Person) -> Unit) {
    if (people.isEmpty()) {
        Text(
            "No suggestions available right now. You can skip this step.",
            color = CineTextSecondary,
            modifier = Modifier.padding(20.dp)
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(people, key = { it.id }) { person ->
            val isSelected = person.id.toString() in selected
            val scale by animateFloatAsState(if (isSelected) 0.92f else 1f, spring(dampingRatio = 0.5f), label = "pick")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { onToggle(person) }
                    .scale(scale)
            ) {
                PersonAvatar(person, size = 88.dp, selected = isSelected)
                Spacer(Modifier.height(6.dp))
                Text(
                    person.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) CineAccent else CineTextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun Comparison(
    pairs: List<Pair<Title, Title>>,
    round: Int,
    onChoose: (Title) -> Unit,
    onSkip: () -> Unit
) {
    val pair = pairs.getOrNull(round)
    if (pair == null) {
        Column(Modifier.padding(20.dp)) {
            Text("Not enough titles to compare right now.", color = CineTextSecondary)
            Spacer(Modifier.height(16.dp))
            CinePrimaryButton(text = "Continue", onClick = onSkip)
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            "Round ${round + 1} of ${pairs.size}",
            style = MaterialTheme.typography.labelLarge,
            color = CineTextSecondary,
            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(pair.first, pair.second).forEachIndexed { index, title ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onChoose(title) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PosterImage(
                        title,
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(title.name, style = MaterialTheme.typography.titleMedium, color = CineTextPrimary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Text(title.year?.toString().orEmpty(), style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                }
                if (index == 0) {
                    Text("VS", color = CineAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun OptionGrid(
    step: OnboardingStep,
    selected: List<String>,
    columns: Int,
    tall: Boolean,
    onToggle: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(step.options, key = { it.id }) { option ->
            val isSelected = option.id in selected
            val scale by animateFloatAsState(if (isSelected) 0.96f else 1f, spring(dampingRatio = 0.5f), label = "pick")
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .scale(scale)
                    .clip(shape)
                    .background(
                        if (isSelected) Brush.linearGradient(listOf(CineAccent.copy(alpha = 0.35f), CineCard))
                        else Brush.linearGradient(listOf(CineCard, CineCard))
                    )
                    .border(if (isSelected) 2.dp else 1.dp, if (isSelected) CineSelectedBorder else Color.White.copy(alpha = 0.08f), shape)
                    .clickable { onToggle(option.id) }
                    .padding(vertical = if (tall) 22.dp else 14.dp, horizontal = 8.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when {
                    option.emoji != null -> Text(option.emoji, fontSize = if (tall) 34.sp else 26.sp)
                    option.sub != null -> Text(option.sub, fontSize = 18.sp, color = CineTextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    option.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = CineTextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun OptionList(step: OnboardingStep, selected: List<String>, onToggle: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(1),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(step.options, key = { it.id }) { option ->
            val isSelected = option.id in selected
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (isSelected) CineAccent.copy(alpha = 0.18f) else CineCard)
                    .border(if (isSelected) 2.dp else 0.dp, if (isSelected) CineSelectedBorder else Color.Transparent, shape)
                    .clickable { onToggle(option.id) }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (option.emoji != null) {
                    Text(option.emoji, fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                }
                Text(option.label, style = MaterialTheme.typography.bodyLarge, color = CineTextPrimary, modifier = Modifier.weight(1f))
                if (isSelected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = CineAccent, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}
