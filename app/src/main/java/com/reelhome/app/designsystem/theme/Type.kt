package com.reelhome.app.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val CineFont = FontFamily.SansSerif

val CineTypography = Typography(
    displaySmall = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.Black, letterSpacing = (-1.2).sp, fontSize = 34.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.85).sp, fontSize = 29.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.65).sp, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.Bold, letterSpacing = (-.45).sp, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = CineFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)
