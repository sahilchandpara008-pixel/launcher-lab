package com.reelhome.app.onboarding

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.reelhome.app.core.model.Countries
import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.Languages
import com.reelhome.app.data.preferences.StepIds
import com.reelhome.app.data.preferences.TasteProfile
import com.reelhome.app.data.preferences.UserPreferencesRepository
import com.reelhome.app.designsystem.components.CineGradientBackground
import com.reelhome.app.designsystem.components.CinePrimaryButton
import com.reelhome.app.designsystem.components.CineSecondaryButton
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class TasteProfileViewModel @Inject constructor(
    preferences: UserPreferencesRepository
) : ViewModel() {
    val profile: StateFlow<TasteProfile> = preferences.tasteProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasteProfile())
}

/** Taste profile: a summary of everything the quiz learned, as grouped chips. */
@Composable
fun TasteProfileScreen(
    onStartExploring: () -> Unit,
    onEdit: () -> Unit,
    startLabel: String = "Start exploring",
    fromQuiz: Boolean = false,
    viewModel: TasteProfileViewModel = hiltViewModel()
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(CineBackdrop)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            if (fromQuiz) ChapterProgress(3, 1f)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                if (profile.favouriteTitles.isNotEmpty()) {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(profile.favouriteTitles.size) { i ->
                            PosterImage(profile.favouriteTitles[i],
                                Modifier.size(72.dp, 106.dp).clip(RoundedCornerShape(12.dp)))
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
                Text(if (profile.isEmpty) "Your taste profile" else "Your taste profile is ready.", fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 30.sp, color = CineTextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (profile.isEmpty) "You haven't answered anything yet. Take the quiz for better picks."
                    else "Here’s what we will build your home screen from.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CineTextSecondary
                )

                ChipSection("Genres", profile.genreIds.map { Genres.name(it) })
                ChipSection("Languages", profile.languages.map { Languages.name(it) })
                ChipSection("Regions", profile.countries.map { Countries.name(it) })
                ChipSection("Watching", labels(profile, StepIds.FORMAT))
                ChipSection("Eras", labels(profile, StepIds.ERA))
                ChipSection("Watch with", labels(profile, StepIds.COMPANY))
                ChipSection("Watch time", labels(profile, StepIds.WATCH_TIME))
                ChipSection("Favourite titles", profile.favouriteTitles.map { it.name })
                ChipSection("Actors", profile.actorIds.mapNotNull { profile.personNames[it.toString()] })
                ChipSection("Directors", profile.directorIds.mapNotNull { profile.personNames[it.toString()] })
                ChipSection("Moods", labels(profile, StepIds.MOOD))
                ChipSection("Stories", labels(profile, StepIds.STORIES))
                ChipSection("Characters", labels(profile, StepIds.CHARACTERS))
                ChipSection("Themes", labels(profile, StepIds.THEMES))
                ChipSection("Audio", labels(profile, StepIds.AUDIO))
                ChipSection("Alerts", labels(profile, StepIds.NOTIFICATIONS))
            }

            SetupButton(startLabel, sparkle = fromQuiz, onClick = onStartExploring)
            if (!fromQuiz) CineSecondaryButton(
                text = "Edit preferences",
                onClick = onEdit,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}

private fun labels(profile: TasteProfile, stepId: String) =
    profile.get(stepId).map { OnboardingSteps.labelFor(stepId, it) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipSection(title: String, values: List<String>) {
    if (values.isEmpty()) return
    Spacer(Modifier.height(20.dp))
    Text(title.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = CineAccentSecondary)
    Spacer(Modifier.height(8.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        values.distinct().forEach { value ->
            Text(
                value,
                style = MaterialTheme.typography.labelLarge,
                color = CineTextPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(.09f))
                    .border(1.dp, Color.White.copy(.18f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

