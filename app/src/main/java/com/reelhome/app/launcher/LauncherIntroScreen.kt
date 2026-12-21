package com.reelhome.app.launcher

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

import androidx.compose.runtime.saveable.rememberSaveable
import com.reelhome.app.onboarding.*

@Composable
fun LauncherIntroScreen(onContinue: () -> Unit) {
    var cancelled by rememberSaveable { mutableStateOf(false) }
    var requesting by remember { mutableStateOf(false) }
    val request = rememberHomeRoleRequest { granted ->
        requesting = false
        if (granted) onContinue() else cancelled = true
    }
    val loop = rememberInfiniteTransition(label = "Home tutorial")
    val beat by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(4900, easing = LinearEasing)), label = "Gesture")
    val second = beat in .44f..0.93f
    val highlight by animateFloatAsState(if (second) 1f else 0f, tween(390), label = "Move fingertip")
    Box(Modifier.fillMaxSize().background(Ink)) {
        Row(Modifier.fillMaxWidth().fillMaxHeight(.76f).scale(1.22f).rotate(-10f).alpha(.56f),
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            repeat(4) { col ->
                Column(Modifier.weight(1f).offset(y = if (col % 2 == 0) (-34).dp else 20.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    repeat(4) { row ->
                        Scene(1 + col + row * 4, Modifier.fillMaxWidth().aspectRatio(.67f).clip(RoundedCornerShape(11.dp)))
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink.copy(.91f), Ink.copy(.3f), Ink, Ink))))
        Column(Modifier.fillMaxSize().systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().clip(CircleShape).background(Ink.copy(.8f)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("Installed", "Movies ready", "Set as home").forEachIndexed { i, text ->
                        if (i != 0) Box(Modifier.width(12.dp).height(2.dp).background(Coral))
                        Icon(if (i == 2) Icons.Rounded.Home else Icons.Rounded.CheckCircle, null,
                            Modifier.size(17.dp), if (i == 2) Coral else Color(0xFF67E8B2))
                        Text(text, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("Press Home. Get movie night.", fontSize = 22.sp, lineHeight = 26.sp,
                    textAlign = TextAlign.Center, letterSpacing = (-.7).sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("Android will show this in two taps", color = Soft, fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 10.dp).background(Ink.copy(.7f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp))
                Crossfade(second, label = "Home instructions") { confirm ->
                    Text(if (confirm) "Step 2 of 2 · Tap “Set as default”" else "Step 1 of 2 · Tap ReelHome",
                        color = Color(0xFFFFB0A6), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.background(Ink.copy(.8f), CircleShape).padding(horizontal = 16.dp, vertical = 8.dp))
                }
                Spacer(Modifier.height(12.dp))
                // Non-interactive illustration. Only the Android chooser can change the Home role.
                Box(Modifier.widthIn(max = 390.dp).fillMaxWidth().padding(bottom = 56.dp)) {
                    Column(Modifier.fillMaxWidth().background(Color(0xFF211E2E), RoundedCornerShape(30.dp)).padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("EXAMPLE", fontSize = 10.sp, color = Soft, letterSpacing = 2.sp)
                        com.reelhome.app.designsystem.components.ReelMark(52.dp)
                        Text("Set ReelHome as your default home app?", fontSize = 20.sp, lineHeight = 24.sp,
                            textAlign = TextAlign.Center, color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth().height(54.dp).background(Coral.copy(.18f + .28f * (1f - highlight)), CircleShape)
                            .border(1.dp, Coral, CircleShape).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.reelhome.app.designsystem.components.ReelMark(29.dp)
                            Text("ReelHome", color = Color.White, modifier = Modifier.weight(1f).padding(start = 12.dp))
                            Icon(if (beat in .21f..0.93f) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                null, tint = Color.White)
                        }
                        Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Home, null, tint = Soft)
                            Text("Current Home", color = Soft, modifier = Modifier.weight(1f).padding(start = 12.dp))
                            Icon(Icons.Rounded.RadioButtonUnchecked, null, tint = Soft)
                        }
                        Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End) {
                            Text("Cancel", color = Soft, fontSize = 14.sp, modifier = Modifier.padding(end = 18.dp))
                            Text("Set as default", color = Color.White, fontSize = 14.sp,
                                modifier = Modifier.background(Coral.copy(.65f * highlight), CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 11.dp))
                        }
                    }
                    Icon(Icons.Rounded.TouchApp, null, tint = Color.White,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .offset(x = ((highlight - .36f) * 112).dp, y = (-55 + 104 * highlight).dp)
                            .size(75.dp).scale(if (beat in .2f..0.25f || beat in .69f..0.74f) .85f else 1f))
                }
            }
            if (cancelled) Text("Your current Home is unchanged. You can try again or skip this step.",
                fontSize = 13.sp, color = Soft, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 26.dp))
            SetupButton(if (cancelled) "Try again" else "Continue", !requesting, arrow = true) {
                requesting = true
                request()
            }
            Text("Keep my current Home", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.clickable(enabled = !requesting, onClick = onContinue).padding(10.dp))
            com.reelhome.app.analytics.MeasurementChoice()
            Text("Your apps stay on your phone. Change Home anytime in Settings.",
                color = Soft, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 10.dp))
        }
    }
}
