package com.reelhome.app.launcher

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelhome.app.analytics.MeasurementChoice
import com.reelhome.app.onboarding.*

@Composable
fun LauncherIntroScreen(onContinue: () -> Unit) {
    var cancelled by rememberSaveable { mutableStateOf(false) }
    var requesting by rememberSaveable { mutableStateOf(false) }
    val request = rememberHomeRoleRequest { granted ->
        requesting = false
        if (granted) onContinue() else cancelled = true
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF321E36), Ink, Ink)))
        .systemBarsPadding().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("REELHOME  /  LAUNCHER PREVIEW", color = Color(0xFFFFBAA9), fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(12.dp))
            Text("Movie night, one tap away", color = Color.White, fontSize = 26.sp,
                lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            LauncherPreview()
            Spacer(Modifier.height(18.dp))
            Text("Set ReelHome as your default Home app to use the launcher. Pressing Home will show your apps and a movie shortcut. You can switch back in Android Settings.",
                color = Color.White, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Movies work with your current home screen too.", color = Soft, fontSize = 13.sp,
                textAlign = TextAlign.Center)
            MeasurementChoice()
        }
        if (cancelled) Text("Home unchanged. Try again or continue to movies.", color = Soft,
            textAlign = TextAlign.Center, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        SetupButton(if (cancelled) "Try again" else "Choose Home app", !requesting, arrow = true) {
            requesting = true
            request()
        }
        TextButton(onClick = onContinue, enabled = !requesting, modifier = Modifier.fillMaxWidth()) {
            Text("Continue to movies", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

// A self-contained illustration. Never enumerate installed apps or launch intents in the preview.
@Composable
private fun LauncherPreview() {
    var drawer by rememberSaveable { mutableStateOf(false) }
    val icons = listOf(Icons.Rounded.Phone, Icons.Rounded.Chat, Icons.Rounded.CameraAlt,
        Icons.Rounded.Settings, Icons.Rounded.CalendarToday, Icons.Rounded.MusicNote,
        Icons.Rounded.Photo, Icons.Rounded.Movie)
    val palette = listOf(0xFF287363, 0xFF3859A6, 0xFF88467F, 0xFF45516A,
        0xFF734EA2, 0xFFAD4555, 0xFF276880, 0xFFAE4C35)
    Column(Modifier.widthIn(max = 326.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp))
        .background(Color(0xFF191925)).border(1.dp, Color.White.copy(.20f), RoundedCornerShape(26.dp))
        .padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(drawer, transitionSpec = {
            val direction = if (targetState) 1 else -1
            (slideInVertically { direction * it / 2 } + fadeIn()) togetherWith
                (slideOutVertically { -direction * it / 2 } + fadeOut())
        }, label = "Home and drawer") { apps ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.fillMaxWidth().height(108.dp).clip(RoundedCornerShape(16.dp))) {
                    if (!apps) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            repeat(4) { Scene(1 + it, Modifier.weight(1f).fillMaxHeight()) }
                        }
                        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEA080813)))))
                        Text("Movie night", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
                    } else {
                        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                            Text("All apps", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                for (i in 4..7) Icon(icons[i], null, tint = Color.White,
                                    modifier = Modifier.size(42.dp).background(Color(palette[i]), CircleShape).padding(10.dp))
                            }
                            Spacer(Modifier.height(2.dp))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    for (i in 0..3) Icon(icons[i], null, tint = Color.White,
                        modifier = Modifier.size(42.dp).background(Color(palette[i]), CircleShape).padding(10.dp))
                }
            }
        }
        TextButton(onClick = { drawer = !drawer }) {
            Icon(if (drawer) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp, null, tint = Color.White)
            Text(if (drawer) "Preview Home" else "Preview app drawer", color = Color.White)
        }
    }
}
