package com.reelhome.app.designsystem.components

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.reelhome.app.R

@Composable
fun ReelMark(size: Dp = 42.dp) {
    Image(painterResource(R.drawable.reel_mark), contentDescription = null, modifier = Modifier.size(size))
}

@Composable
fun PageHeading(title: String, modifier: Modifier = Modifier, detail: String? = null) {
    Row(modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = CineTextPrimary,
            modifier = Modifier.weight(1f).semantics { heading() })
        detail?.let { Capsule(it) }
    }
}

@Composable
fun Capsule(label: String, tint: Color = CineAccentSecondary) {
    Text(label, color = tint, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp,
        modifier = Modifier.background(tint.copy(.1f), CircleShape).border(1.dp, tint.copy(.2f), CircleShape)
            .padding(horizontal = 11.dp, vertical = 5.dp))
}

@Composable
fun SettingHeading(icon: ImageVector, title: String) {
    Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(32.dp).background(CineAccent.copy(.13f), CircleShape).padding(7.dp), tint = CineAccent)
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
    }
}

fun Modifier.cinePanel(radius: Dp = 20.dp): Modifier {
    val corners = RoundedCornerShape(radius)
    return clip(corners).background(CinePanel).border(1.dp, CineOutline, corners)
}
