package com.faysoft.tvambience.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.neonGlowAccent
import com.faysoft.tvambience.ui.theme.neonSurfaceBase
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
class TvPivotBringIntoViewSpec(
    private val parentFraction: Float = 0.08f,
    private val childFraction: Float = 0f
) : BringIntoViewSpec {

    override val scrollAnimationSpec: AnimationSpec<Float> = tween(
        durationMillis = 160,
        easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
    )

    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float
    ): Float {
        val trailingEdge = offset + size
        val itemSize = abs(trailingEdge - offset)
        val childSmallerThanParent = itemSize <= containerSize
        val initialTarget = parentFraction * containerSize - (childFraction * itemSize)
        val availableSpace = containerSize - initialTarget

        val targetLeading = if (childSmallerThanParent && availableSpace < itemSize) {
            containerSize - itemSize
        } else {
            initialTarget
        }
        return offset - targetLeading
    }
}

@Composable
fun TvBrandMark(
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 28.dp, height = 22.dp)) {
        val w = size.width
        val h = size.height

        // Stylized flame silhouette matching tv_banner.xml
        val outerFlame = Path().apply {
            moveTo(w * 0.29f, h * 0.10f)
            cubicTo(w * 0.40f, h * 0.32f, w * 0.50f, h * 0.46f, w * 0.50f, h * 0.68f)
            cubicTo(w * 0.50f, h * 0.86f, w * 0.39f, h * 0.96f, w * 0.26f, h * 0.96f)
            cubicTo(w * 0.12f, h * 0.96f, w * 0.02f, h * 0.86f, w * 0.02f, h * 0.68f)
            cubicTo(w * 0.02f, h * 0.48f, w * 0.15f, h * 0.32f, w * 0.19f, h * 0.16f)
            cubicTo(w * 0.22f, h * 0.28f, w * 0.25f, h * 0.30f, w * 0.29f, h * 0.10f)
            close()
        }
        drawPath(path = outerFlame, color = accent)

        val innerFlame = Path().apply {
            moveTo(w * 0.27f, h * 0.46f)
            cubicTo(w * 0.33f, h * 0.56f, w * 0.37f, h * 0.63f, w * 0.37f, h * 0.74f)
            cubicTo(w * 0.37f, h * 0.84f, w * 0.32f, h * 0.90f, w * 0.26f, h * 0.90f)
            cubicTo(w * 0.20f, h * 0.90f, w * 0.15f, h * 0.84f, w * 0.15f, h * 0.74f)
            cubicTo(w * 0.15f, h * 0.63f, w * 0.21f, h * 0.56f, w * 0.27f, h * 0.46f)
            close()
        }
        drawPath(path = innerFlame, color = Color(0xFFFFE1B8))

        // Three ambient wave bars beside the flame
        val barWidth = w * 0.095f
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val bars = listOf(
            Triple(0.62f, 0.42f, 0.84f),
            Triple(0.76f, 0.24f, 0.84f),
            Triple(0.90f, 0.50f, 0.84f)
        )
        bars.forEachIndexed { index, (xFrac, topFrac, bottomFrac) ->
            drawRoundRect(
                color = if (index == 1) accent else accent.copy(alpha = 0.75f),
                topLeft = Offset(w * xFrac, h * topFrac),
                size = Size(barWidth, h * (bottomFrac - topFrac)),
                cornerRadius = radius
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LiveHeaderClock(modifier: Modifier = Modifier) {
    val activeLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    var timeText by remember { mutableStateOf("") }
    LaunchedEffect(activeLocale) {
        val formatter = SimpleDateFormat("HH:mm", activeLocale)
        while (true) {
            timeText = formatter.format(Date())
            delay(15_000L)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x88111622))
            .border(1.dp, AmbienceColors.GlassBorderSubtle, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = timeText,
            color = AmbienceColors.OnSurface.copy(alpha = 0.90f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

suspend fun requestFocusSafely(focusRequester: FocusRequester, attempts: Int = 6): Boolean {
    repeat(attempts) {
        withFrameNanos { }
        if (runCatching { focusRequester.requestFocus() }.isSuccess) {
            return true
        }
    }
    return false
}

fun Modifier.themeNeonGlassSurface(
    accent: Color,
    cornerRadius: Dp = 22.dp,
    baseColor: Color = AmbienceColors.GlassDrawer,
    tintFraction: Float = 0.12f,
    glowSpread: Dp = 16.dp,
    glowAlpha: Float = 0.28f,
    borderWidth: Dp = 1.25.dp
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val brightEdge = neonGlowAccent(accent)
    return this
        .drawBehind {
            val spreadPx = glowSpread.toPx()
            val baseRadiusPx = cornerRadius.toPx()
            val rings = listOf(
                1.00f to 0.14f,
                0.66f to 0.24f,
                0.34f to 0.42f
            )
            rings.forEach { (scale, alphaMul) ->
                val expand = spreadPx * scale
                drawRoundRect(
                    color = accent.copy(alpha = (glowAlpha * alphaMul).coerceIn(0f, 0.5f)),
                    topLeft = Offset(-expand, -expand),
                    size = Size(size.width + expand * 2f, size.height + expand * 2f),
                    cornerRadius = CornerRadius(baseRadiusPx + expand, baseRadiusPx + expand)
                )
            }
        }
        .clip(shape)
        .background(neonSurfaceBase(accent = accent, base = baseColor, tintFraction = tintFraction))
        .background(
            Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = 0.17f),
                    accent.copy(alpha = 0.05f),
                    Color.Transparent,
                    accent.copy(alpha = 0.08f)
                )
            )
        )
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    brightEdge.copy(alpha = 0.78f),
                    accent.copy(alpha = 0.36f),
                    accent.copy(alpha = 0.20f),
                    brightEdge.copy(alpha = 0.52f)
                )
            ),
            shape = shape
        )
}

fun Modifier.themeNeonEdgeDrawer(
    accent: Color,
    cornerRadius: Dp = 24.dp,
    baseColor: Color = AmbienceColors.GlassDrawer,
    tintFraction: Float = 0.12f,
    glowSpread: Dp = 18.dp,
    glowAlpha: Float = 0.28f,
    borderWidth: Dp = 1.25.dp
): Modifier {
    val shape = RoundedCornerShape(topEnd = cornerRadius, bottomEnd = cornerRadius)
    val brightEdge = neonGlowAccent(accent)
    return this
        .drawBehind {
            val spreadPx = glowSpread.toPx()
            val isRtl = layoutDirection == LayoutDirection.Rtl
            val bands = listOf(
                1.00f to 0.16f,
                0.60f to 0.28f,
                0.28f to 0.44f
            )
            bands.forEach { (scale, alphaMul) ->
                val w = spreadPx * scale
                val left = if (isRtl) -w else size.width - w * 0.25f
                val width = w * 1.25f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = if (isRtl) {
                            listOf(Color.Transparent, accent.copy(alpha = glowAlpha * alphaMul))
                        } else {
                            listOf(accent.copy(alpha = glowAlpha * alphaMul), Color.Transparent)
                        },
                        startX = left,
                        endX = left + width
                    ),
                    topLeft = Offset(left, 0f),
                    size = Size(width, size.height)
                )
            }
        }
        .clip(shape)
        .background(neonSurfaceBase(accent = accent, base = baseColor, tintFraction = tintFraction))
        .background(
            Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = 0.16f),
                    accent.copy(alpha = 0.05f),
                    Color.Transparent
                )
            )
        )
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    brightEdge.copy(alpha = 0.72f),
                    accent.copy(alpha = 0.34f),
                    brightEdge.copy(alpha = 0.48f)
                )
            ),
            shape = shape
        )
}
