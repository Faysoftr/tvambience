package com.faysoft.tvambience.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme

object AmbienceColors {
    val Background = Color(0xFF07090E)
    val Surface = Color(0xFF111622)
    val SurfaceElevated = Color(0xFF181F30)
    val SurfaceVariant = Color(0xFF1F283B)
    val WarmAmber = Color(0xFFFF9A4A)
    val WarmAmberSoft = Color(0xFFFFC085)
    val OnSurface = Color(0xFFF6F4EF)
    val SecondaryText = Color(0xFFA8B1C2)
    val MutedText = Color(0xFF7B859B)
    val GlassBar = Color(0xDE0A0E17)
    val GlassDrawer = Color(0xED090D16)
    val GlassChip = Color(0xCC1B2334)
    val GlassBorder = Color(0x30FFFFFF)
    val GlassBorderSubtle = Color(0x1CFFFFFF)
    val DarkInk = Color(0xFF0E0B08)
    val LightInk = Color(0xFFFAF8F5)
}

@OptIn(ExperimentalTvMaterial3Api::class)
val TvAmbienceTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 42.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontSize = 36.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.Normal
    ),
    displaySmall = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Normal
    ),
    headlineLarge = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelSmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    )
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvDarkColorScheme = darkColorScheme(
    primary = AmbienceColors.WarmAmber,
    onPrimary = AmbienceColors.DarkInk,
    primaryContainer = Color(0xFF3A2412),
    onPrimaryContainer = AmbienceColors.WarmAmberSoft,
    secondary = Color(0xFF66C7B8),
    onSecondary = Color(0xFF061E1B),
    background = AmbienceColors.Background,
    onBackground = AmbienceColors.OnSurface,
    surface = AmbienceColors.Surface,
    onSurface = AmbienceColors.OnSurface,
    surfaceVariant = AmbienceColors.SurfaceVariant,
    onSurfaceVariant = AmbienceColors.SecondaryText
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvAmbienceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TvDarkColorScheme,
        typography = TvAmbienceTypography,
        content = content
    )
}

fun contrastingOnAccent(accent: Color): Color =
    if (accent.luminance() > 0.42f) AmbienceColors.DarkInk else AmbienceColors.LightInk

fun parseHexColor(hex: String, fallback: Color = AmbienceColors.WarmAmber): Color {
    val clean = hex.trim().removePrefix("#")
    val value = clean.toLongOrNull(16) ?: return fallback
    return when (clean.length) {
        6 -> Color(0xFF000000L or value)
        8 -> Color(value)
        else -> fallback
    }
}

fun neonSurfaceBase(
    accent: Color,
    base: Color = AmbienceColors.GlassDrawer,
    tintFraction: Float = 0.12f
): Color = lerp(base, accent.copy(alpha = base.alpha), tintFraction.coerceIn(0f, 0.35f))

fun neonGlowAccent(accent: Color): Color = lerp(accent, Color.White, 0.24f)
