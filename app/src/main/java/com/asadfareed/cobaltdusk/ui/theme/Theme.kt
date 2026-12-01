package com.asadfareed.cobaltdusk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Space {
    val Void = Color(0xFF05070F)
    val Deep = Color(0xFF0B1430)
    val Panel = Color(0xFF111A33)
    val PanelHigh = Color(0xFF182448)
    val Line = Color(0xFF26345F)
    val Accent = Color(0xFF7C8CFF)   // periwinkle
    val Star = Color(0xFFFFE9A8)     // warm starlight
    val Text = Color(0xFFEDF1FF)
    val Muted = Color(0xFF8E9AC4)
    val Ground = Color(0xFF0A1A14)
    val Horizon = Color(0xFF3F7D5C)
    val Good = Color(0xFF4ADE80)
}

private val Sans = FontFamily.SansSerif

@Composable
fun CobaltduskTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Space.Accent,
            onPrimary = Space.Void,
            secondary = Space.Star,
            background = Space.Void,
            onBackground = Space.Text,
            surface = Space.Panel,
            onSurface = Space.Text,
            surfaceVariant = Space.PanelHigh,
            onSurfaceVariant = Space.Muted,
            surfaceContainer = Space.Panel,
            surfaceContainerLow = Space.Panel,
            outline = Space.Line,
        ),
        typography = Typography(
            headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 26.sp),
            titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
            titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
            bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.sp),
            labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp),
        ),
        content = content,
    )
}
