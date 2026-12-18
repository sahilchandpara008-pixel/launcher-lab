package com.cinehome.entertainment.launcher.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cinehome.entertainment.launcher.designsystem.components.CineEmptyState
import com.cinehome.entertainment.launcher.designsystem.components.CineGradientBackground
import com.cinehome.entertainment.launcher.designsystem.components.CinePrimaryButton

/** Phase 1 entry point. Phase 3 replaces the body with the 28-screen questionnaire. */
@Composable
fun OnboardingEntryScreen(onSkip: () -> Unit) {
    CineGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            CineEmptyState(
                title = "Tell us what you love to watch",
                message = "The taste quiz arrives in Phase 3. Skip for now and you can take it later from your profile.",
                modifier = Modifier.weight(1f)
            )
            CinePrimaryButton(
                text = "Skip for now",
                onClick = onSkip,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }
    }
}
