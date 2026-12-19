package com.reelhome.app.splash

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reelhome.app.onboarding.Coral
import com.reelhome.app.onboarding.Scene
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashRoute(
    onFinished: (String) -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    LaunchedEffect(destination) {
        destination?.let(onFinished)
    }
    SplashContent(viewModel::accelerate)
}

@Composable
fun SplashContent(onAccelerate: () -> Unit = {}) {
    val progress = remember { Animatable(0f) }
    var accelerated by remember { mutableStateOf(false) }
    LaunchedEffect(accelerated) {
        progress.animateTo(1f, tween(if (accelerated) 280 else 1460, easing = LinearEasing))
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF07060B)).systemBarsPadding()
        .clickable {
            accelerated = true
            onAccelerate()
        }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(78) { i ->
                val a = i * .145f + progress.value * 3.4f
                val r = size.minDimension * (.21f + i * .006f)
                val delta = Offset(cos(a), sin(a))
                drawLine(if (i % 4 == 0) Coral else Color.White.copy(.44f),
                    center + delta * r, center + delta * (r + i * .54f), 1.4f)
            }
        }
        repeat(10) { i ->
            Scene(1 + i * 3, Modifier.size(48.dp, 72.dp).graphicsLayer {
                val t = (progress.value + i * .1f) % 1f
                val angle = i * 2.4f + progress.value * 1.7f
                val radius = (144 + t * t * 350).dp.toPx()
                translationX = cos(angle) * radius
                translationY = sin(angle) * radius
                scaleX = .28f + t
                scaleY = scaleX
                alpha = (t * 4).coerceAtMost(.9f)
                rotationZ = cos(angle) * 12
            }.clip(RoundedCornerShape(4.dp)))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔥  Trending now", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.background(Color.Black, CircleShape).border(1.dp, Coral, CircleShape)
                    .padding(horizontal = 13.dp, vertical = 5.dp))
            Box(Modifier.padding(vertical = 20.dp).size(148.dp).background(Brush.radialGradient(
                listOf(Coral.copy(.37f), Color(0xFF0A0911))), CircleShape), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { progress.value }, modifier = Modifier.fillMaxSize(),
                    color = Coral, trackColor = Color.White.copy(.22f), strokeWidth = 3.dp)
                Text("${(progress.value * 100).toInt()}%", color = Color.White,
                    fontSize = 40.sp, fontWeight = FontWeight.Black)
            }
            Text("Finding what’s trending today", color = Color.White, fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.background(Color.Black.copy(.72f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 4.dp))
        }
        Row(Modifier.align(Alignment.TopCenter).padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            com.reelhome.app.designsystem.components.ReelMark(38.dp)
            Text(" ReelHome", color = Color.White, style = MaterialTheme.typography.titleLarge)
        }
        Text("⚡  Tap for warp speed", color = Color.White, fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}
