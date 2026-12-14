package dev.monolith.launcher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object MonoColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF070707)
    val SurfaceElevated = Color(0xFF0E0E0E)
    val Border = Color(0xFF242424)
    val BorderActive = Color(0xFFDADADA)
    val TextPrimary = Color(0xFFF5F5F5)
    val TextSecondary = Color(0xFF888888)
    val TextMuted = Color(0xFF4F4F4F)
}

object MonoType {
    val ClockLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Light,
        fontSize = 54.sp,
        letterSpacing = (-2).sp,
        color = MonoColors.TextPrimary
    )

    val ClockSeconds = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        color = MonoColors.TextMuted
    )

    val LabelMono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        color = MonoColors.TextSecondary
    )

    val AppItem = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        letterSpacing = 0.3.sp,
        color = MonoColors.TextPrimary
    )

    val IndexMono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = MonoColors.TextMuted
    )
}
