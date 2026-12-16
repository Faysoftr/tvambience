package com.faysoft.tvambience.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object AmbienceColors {
    val Background = Color(0xFF0B0D12)
    val Surface = Color(0xFF161B26)
    val SurfaceVariant = Color(0xFF202736)
    val WarmAmber = Color(0xFFFF9A4A)
    val WarmAmberSoft = Color(0xFFFFC085)
    val OnSurface = Color(0xFFF5F2EB)
    val SecondaryText = Color(0xFFA3ACBD)
    val GlassBar = Color(0xCC0D111A)
    val GlassChip = Color(0xFF1E2534)
}

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvDarkColorScheme = darkColorScheme(
    primary = AmbienceColors.WarmAmber,
    onPrimary = Color(0xFF1A0F05),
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
        content = content
    )
}

fun parseHexColor(hex: String, fallback: Color = AmbienceColors.WarmAmber): Color {
    val clean = hex.trim().removePrefix("#")
    val value = clean.toLongOrNull(16) ?: return fallback
    return when (clean.length) {
        6 -> Color(0xFF000000L or value)
        8 -> Color(value)
        else -> fallback
    }
}
