package com.reelhome.app.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.reelhome.app.designsystem.components.CineGradientBackground
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary

/** Lets the person choose the full 27-question quiz, the quick 7, or skip. */
@Composable
fun OnboardingEntryScreen(
    onStart: (mode: String) -> Unit,
    onSkip: () -> Unit
) {
    CineGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Spacer(Modifier.weight(1f))
            Text("🎬", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(12.dp))
            Text("Tell us what you love to watch", style = MaterialTheme.typography.headlineLarge, color = CineTextPrimary)
            Spacer(Modifier.height(8.dp))
            Text(
                "Your answers stay on this phone and shape your recommendations. You can change them any time in Profile.",
                style = MaterialTheme.typography.bodyLarge,
                color = CineTextSecondary
            )
            Spacer(Modifier.height(28.dp))
            ModeCard(
                title = "Quick setup",
                body = "${OnboardingSteps.quick.size} questions, about a minute",
                highlighted = true,
                onClick = { onStart(OnboardingSteps.MODE_QUICK) }
            )
            Spacer(Modifier.height(12.dp))
            ModeCard(
                title = "Full taste quiz",
                body = "${OnboardingSteps.full.size} questions for the sharpest picks",
                highlighted = false,
                onClick = { onStart(OnboardingSteps.MODE_FULL) }
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Skip for now", color = CineTextSecondary)
            }
        }
    }
}

@Composable
private fun ModeCard(title: String, body: String, highlighted: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (highlighted) CineAccent.copy(alpha = 0.22f) else CineCard)
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = CineTextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = CineTextSecondary)
    }
}
