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
                Text("Optional · Android asks you to confirm", color = Soft, fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 10.dp).background(Ink.copy(.7f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp))
                Spacer(Modifier.height(26.dp))
                Icon(Icons.Rounded.Home, null, tint = Coral, modifier = Modifier.size(72.dp))
                Text("Make ReelHome your Home app", fontSize = 20.sp, color = Color.White,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("When you press Home, you’ll see ReelHome’s app drawer and movie shortcuts instead of your current launcher. Choose ReelHome in Android’s Home app settings to finish setup.",
                    modifier = Modifier.padding(16.dp), fontSize = 15.sp, lineHeight = 22.sp,
                    textAlign = TextAlign.Center, color = Soft)
            }
            if (cancelled) Text("Your current Home is unchanged. You can try again or skip this step.",
                fontSize = 13.sp, color = Soft, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 26.dp))
            SetupButton(if (cancelled) "Try again" else "Choose Home app", !requesting, arrow = true) {
                requesting = true
                request()
            }
            Text("Continue to movies", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.clickable(enabled = !requesting, onClick = onContinue).padding(10.dp))
            com.reelhome.app.analytics.MeasurementChoice()
            Text("Your apps stay on your phone. Change Home anytime in Settings.",
                color = Soft, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 10.dp))
        }
    }
}
