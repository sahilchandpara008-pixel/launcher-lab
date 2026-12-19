package com.reelhome.app.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

val CineBackground = Color(0xFF0B0B13)
val CineSurface = Color(0xFF14141F)
val CineCard = Color(0xFF21212F)
val CineAccent = Color(0xFFFF766B)
val CineAccentSecondary = Color(0xFFFFAB72)
val CineTextPrimary = Color(0xFFFFF9F7)
val CineTextSecondary = Color(0xFFBCB9CB)
val CineSelectedBorder = Color(0xFFFF8679)
val CineOutline = Color(0x28FFFFFF)
val CineGold = Color(0xFFFFD182)
val CineAction = Brush.horizontalGradient(listOf(Color(0xFFFF687C), CineAccent, Color(0xFFFF9968)))
val CineBackdrop = Brush.verticalGradient(listOf(Color(0xFF211520), CineBackground, CineBackground))
val CinePanel = Brush.linearGradient(listOf(Color(0xFF252432), CineSurface))
