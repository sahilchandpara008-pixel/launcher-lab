package com.cinehome.entertainment.launcher.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cinehome.entertainment.launcher.R
import com.cinehome.entertainment.launcher.designsystem.theme.CineAccent
import com.cinehome.entertainment.launcher.designsystem.theme.CineBackground
import com.cinehome.entertainment.launcher.designsystem.theme.CineTextPrimary
import com.cinehome.entertainment.launcher.designsystem.theme.CineTextSecondary
import kotlinx.coroutines.launch

@Composable
fun SplashRoute(
    onFinished: (String) -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    LaunchedEffect(destination) {
        destination?.let(onFinished)
    }
    SplashContent()
}

@Composable
fun SplashContent() {
    val fade = remember { Animatable(0f) }
    val scale = remember { Animatable(0.82f) }

    LaunchedEffect(Unit) {
        launch { fade.animateTo(1f, tween(durationMillis = 700)) }
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CineBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_splash_logo),
                contentDescription = null,
                modifier = Modifier
                    .size(112.dp)
                    .graphicsLayer {
                        alpha = fade.value
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "CineHome",
                style = MaterialTheme.typography.headlineLarge,
                color = CineTextPrimary,
                modifier = Modifier.alpha(fade.value)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Movies, series and your apps in one home",
                style = MaterialTheme.typography.bodyMedium,
                color = CineTextSecondary,
                modifier = Modifier.alpha(fade.value)
            )
            Spacer(Modifier.height(36.dp))
            CircularProgressIndicator(
                color = CineAccent,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
