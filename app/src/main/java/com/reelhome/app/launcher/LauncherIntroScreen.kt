package com.reelhome.app.launcher

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.components.CineGradientBackground
import com.reelhome.app.designsystem.components.CinePrimaryButton
import com.reelhome.app.designsystem.components.CineSecondaryButton
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineAccentSecondary
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary

/**
 * Explains the optional launcher and lets the person choose. "Set as Home"
 * opens Android's own chooser once; after an answer, either way, the screen
 * only offers Continue. It is never shown again automatically.
 */
@Composable
fun LauncherIntroScreen(onContinue: () -> Unit) {
    // null = not asked yet, true = ReelHome is home, false = person said no
    var outcome by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val requestHome = rememberHomeRoleRequest { isHome -> outcome = isHome }

    CineGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Text(
                    text = "Press Home. Get movie night.",
                    style = MaterialTheme.typography.headlineLarge,
                    color = CineTextPrimary
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "ReelHome can be your phone's home screen: all your apps, with movies one tap away. It's optional, and you can switch back any time.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CineTextSecondary
                )
                Spacer(Modifier.height(24.dp))

                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LauncherDemo()
                }

                Spacer(Modifier.height(24.dp))
                Text("How it works", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
                Spacer(Modifier.height(10.dp))
                SetupStep(1, "Tap Set as Home below.")
                SetupStep(2, "Android asks which home app to use. Choose ReelHome, then tap Set as default.")
                Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                    ChooserExample()
                }
                SetupStep(3, "Press Home any time to come back to it.")

                Spacer(Modifier.height(14.dp))
                Text("Changing your mind", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Go to Settings > Apps > Default apps > Home app and pick your previous home screen. Your apps and data aren't changed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CineTextSecondary
                )

                when (outcome) {
                    true -> StatusNote("ReelHome is now your home screen. Press Home to see it.", CineAccent)
                    false -> StatusNote(
                        "No problem, your current home screen stays. You can turn this on later from Profile.",
                        CineTextSecondary
                    )
                    null -> Unit
                }
            }

            if (outcome == null) {
                CinePrimaryButton(
                    text = "Set as Home",
                    onClick = requestHome,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)
                )
                CineSecondaryButton(
                    text = "Continue without launcher",
                    onClick = onContinue,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            } else {
                CinePrimaryButton(
                    text = "Continue",
                    onClick = onContinue,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun SetupStep(number: Int, text: String) {
    Row(
        modifier = Modifier.padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(CineAccent),
            contentAlignment = Alignment.Center
        ) {
            Text("$number", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = CineTextPrimary)
    }
}

@Composable
private fun StatusNote(text: String, color: Color) {
    Spacer(Modifier.height(16.dp))
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
}

private val DemoIconColors = listOf(
    Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFFC107), Color(0xFFE91E63),
    Color(0xFF9C27B0), Color(0xFF00BCD4), Color(0xFFFF5722), Color(0xFF8BC34A)
)

/** A small looping mock-up of the ReelHome home screen filling in. */
@Composable
private fun LauncherDemo() {
    val transition = rememberInfiniteTransition(label = "launcherDemo")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 3600, easing = LinearEasing), RepeatMode.Restart),
        label = "progress"
    )
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .width(160.dp)
            .height(280.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF2A1830), Color(0xFF15151D))))
            .border(2.dp, CineTextSecondary.copy(alpha = 0.35f), shape)
            .padding(12.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Text("9:41", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
            Text("Movie night", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
            Spacer(Modifier.height(8.dp))

            val cardAlpha = (progress * 6f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(CineAccent.copy(alpha = cardAlpha), CineAccentSecondary.copy(alpha = cardAlpha))
                        )
                    )
            )
            Spacer(Modifier.height(12.dp))

            for (row in 0 until 3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (column in 0 until 4) {
                        val index = row * 4 + column
                        val alpha = (progress * 18f - 2f - index).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(DemoIconColors[index % DemoIconColors.size].copy(alpha = alpha))
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CineCard.copy(alpha = 0.8f))
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(4) {
                    Box(
                        Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.55f))
                    )
                }
            }
        }
    }
}

/**
 * A small, clearly labelled picture of what Android's chooser looks like, so people
 * know what to tap. It sits inside a phone frame, is captioned as an example, is
 * not tappable and is never shown on its own: the real dialog only opens from
 * the Set as Home button.
 */
@Composable
private fun ChooserExample() {
    val frame = RoundedCornerShape(22.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(220.dp)
                .clip(frame)
                .background(Color(0xFF15151D))
                .border(2.dp, CineTextSecondary.copy(alpha = 0.35f), frame)
                .padding(12.dp)
                .clearAndSetSemantics {
                    contentDescription = "Example of Android's home app question. Choose ReelHome, then tap Set as default."
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF2B2B33))
                    .padding(12.dp)
            ) {
                Text(
                    "Set ReelHome as your default home app?",
                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(10.dp))
                ExampleOption("ReelHome", selected = true)
                ExampleOption("Your current home app", selected = false)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    Spacer(Modifier.width(14.dp))
                    Text("Set as default", color = CineAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Example. The real question comes from Android and may look a little different on your phone.",
            style = MaterialTheme.typography.bodySmall,
            color = CineTextSecondary
        )
    }
}

@Composable
private fun ExampleOption(label: String, selected: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CineAccent.copy(alpha = 0.22f) else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .border(2.dp, if (selected) CineAccent else Color.White.copy(alpha = 0.5f), CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(if (selected) CineAccent else Color.Transparent)
        )
    }
}
