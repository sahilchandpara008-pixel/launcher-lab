package com.cinehome.entertainment.launcher.launcher

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cinehome.entertainment.launcher.designsystem.components.CineGradientBackground
import com.cinehome.entertainment.launcher.designsystem.components.CinePrimaryButton
import com.cinehome.entertainment.launcher.designsystem.theme.CineAccent
import com.cinehome.entertainment.launcher.designsystem.theme.CineCard
import com.cinehome.entertainment.launcher.designsystem.theme.CineTextPrimary
import com.cinehome.entertainment.launcher.designsystem.theme.CineTextSecondary

/**
 * Phase 1: explains the launcher. Phase 2 adds the real "Set as Home" button
 * (genuine Android chooser via RoleManager) and "Continue without launcher".
 */
@Composable
fun LauncherIntroScreen(onContinue: () -> Unit) {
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
                    text = "Your home screen, with movie night built in",
                    style = MaterialTheme.typography.headlineLarge,
                    color = CineTextPrimary
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "CineHome can work as your phone's home screen. It's optional, and you can switch back any time.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CineTextSecondary
                )
                Spacer(Modifier.height(28.dp))

                FeatureRow(
                    icon = Icons.Rounded.Apps,
                    title = "All your apps",
                    body = "App drawer, search, dock and home pages. Your apps and data stay as they are."
                )
                FeatureRow(
                    icon = Icons.Rounded.Movie,
                    title = "Movie discovery one tap away",
                    body = "Trending titles and picks for you, right next to your apps."
                )
                FeatureRow(
                    icon = Icons.Rounded.Undo,
                    title = "Switch back whenever you like",
                    body = "Settings > Apps > Default apps > Home app, then pick your previous home screen."
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Home-screen setup arrives in the next build. For now, continue to the app.",
                    style = MaterialTheme.typography.labelMedium,
                    color = CineTextSecondary
                )
            }

            CinePrimaryButton(
                text = "Continue",
                onClick = onContinue,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(CineCard, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = CineAccent)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = CineTextSecondary)
        }
    }
}
