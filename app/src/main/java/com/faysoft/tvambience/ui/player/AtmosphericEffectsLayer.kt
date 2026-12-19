package com.faysoft.tvambience.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Immutable
private data class ParticleSeed(
    val x0: Float,
    val y0: Float,
    val speedX: Float,
    val speedY: Float,
    val sizeDp: Float,
    val baseAlpha: Float,
    val phase: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val variant: Int
)

@Composable
fun AtmosphericEffectsLayer(
    effect: AtmosphericVisualEffect?,
    accent: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    var lastActiveEffect by remember { mutableStateOf(effect) }
    if (effect != null) {
        lastActiveEffect = effect
    }
    val renderEffect = effect ?: lastActiveEffect

    val layerAlpha by animateFloatAsState(
        targetValue = if (effect != null) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "atmospheric_layer_alpha"
    )

    if (renderEffect == null || layerAlpha <= 0.005f) return

    val seeds = remember(renderEffect) { generateSeeds(renderEffect) }
    val heartUnitPath = remember { buildHeartUnitPath() }
    val leafUnitPath = remember { buildLeafUnitPath() }
    var elapsedSec by remember(renderEffect) { mutableFloatStateOf(0f) }

    LaunchedEffect(renderEffect, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val deltaSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += deltaSec
                }
                lastNanos = now
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        when (renderEffect) {
            AtmosphericVisualEffect.SNOW -> drawSnow(seeds, elapsedSec, layerAlpha)
            AtmosphericVisualEffect.EMBERS -> drawEmbers(seeds, elapsedSec, accent, layerAlpha)
            AtmosphericVisualEffect.RAIN -> drawRain(seeds, elapsedSec, layerAlpha)
            AtmosphericVisualEffect.PETALS -> drawPetals(seeds, elapsedSec, accent, layerAlpha)
            AtmosphericVisualEffect.LEAVES -> drawLeaves(seeds, elapsedSec, layerAlpha, leafUnitPath)
            AtmosphericVisualEffect.HEARTS -> drawHearts(seeds, elapsedSec, accent, layerAlpha, heartUnitPath)
            AtmosphericVisualEffect.SUNLIGHT_MIST -> drawSunlightMist(seeds, elapsedSec, layerAlpha)
            AtmosphericVisualEffect.DUST_WIND -> drawDustWind(seeds, elapsedSec, accent, layerAlpha)
            AtmosphericVisualEffect.FIREFLIES -> drawFireflies(seeds, elapsedSec, accent, layerAlpha)
            AtmosphericVisualEffect.STARLIGHT -> drawStarlight(seeds, elapsedSec, accent, layerAlpha)
        }
    }
}

private fun generateSeeds(effect: AtmosphericVisualEffect): List<ParticleSeed> {
    val rng = Random(effect.ordinal * 9973 + 42)
    val count = when (effect) {
        AtmosphericVisualEffect.SNOW -> 74
        AtmosphericVisualEffect.EMBERS -> 58
        AtmosphericVisualEffect.RAIN -> 120
        AtmosphericVisualEffect.PETALS -> 42
        AtmosphericVisualEffect.LEAVES -> 46
        AtmosphericVisualEffect.HEARTS -> 38
        AtmosphericVisualEffect.SUNLIGHT_MIST -> 44
        AtmosphericVisualEffect.DUST_WIND -> 54
        AtmosphericVisualEffect.FIREFLIES -> 34
        AtmosphericVisualEffect.STARLIGHT -> 56
    }

    return List(count) { idx ->
        val layer = idx % 3
        when (effect) {
            AtmosphericVisualEffect.SNOW -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = 0.008f + layer * 0.004f,
                speedY = 0.032f + layer * 0.022f + rng.nextFloat() * 0.015f,
                sizeDp = 1.8f + layer * 1.3f + rng.nextFloat() * 0.8f,
                baseAlpha = 0.35f + layer * 0.16f + rng.nextFloat() * 0.12f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.012f + rng.nextFloat() * 0.018f,
                swayFreq = 0.55f + rng.nextFloat() * 0.65f,
                variant = layer
            )

            AtmosphericVisualEffect.EMBERS -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = (rng.nextFloat() - 0.5f) * 0.016f,
                speedY = -(0.045f + layer * 0.024f + rng.nextFloat() * 0.025f),
                sizeDp = 1.6f + layer * 0.9f + rng.nextFloat() * 0.9f,
                baseAlpha = 0.50f + rng.nextFloat() * 0.40f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.015f + rng.nextFloat() * 0.025f,
                swayFreq = 1.1f + rng.nextFloat() * 1.4f,
                variant = layer
            )

            AtmosphericVisualEffect.RAIN -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = 0.105f + layer * 0.024f,
                speedY = 0.68f + layer * 0.22f + rng.nextFloat() * 0.20f,
                sizeDp = 16f + layer * 9f + rng.nextFloat() * 8f,
                baseAlpha = 0.18f + layer * 0.09f + rng.nextFloat() * 0.08f,
                phase = rng.nextFloat(),
                swayAmp = 0f,
                swayFreq = 0f,
                variant = layer
            )

            AtmosphericVisualEffect.PETALS -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = 0.016f + rng.nextFloat() * 0.016f,
                speedY = 0.026f + layer * 0.012f + rng.nextFloat() * 0.012f,
                sizeDp = 3.2f + layer * 1.2f + rng.nextFloat() * 1.2f,
                baseAlpha = 0.28f + rng.nextFloat() * 0.30f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.018f + rng.nextFloat() * 0.022f,
                swayFreq = 0.7f + rng.nextFloat() * 0.7f,
                variant = idx % 4
            )

            AtmosphericVisualEffect.LEAVES -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = 0.018f + rng.nextFloat() * 0.024f,
                speedY = 0.032f + layer * 0.014f + rng.nextFloat() * 0.012f,
                sizeDp = 8.0f + layer * 2.5f + rng.nextFloat() * 2.5f,
                baseAlpha = 0.42f + layer * 0.10f + rng.nextFloat() * 0.16f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.018f + rng.nextFloat() * 0.022f,
                swayFreq = 0.65f + rng.nextFloat() * 0.75f,
                variant = idx % 6
            )

            AtmosphericVisualEffect.HEARTS -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = (rng.nextFloat() - 0.5f) * 0.010f,
                speedY = -(0.028f + layer * 0.015f + rng.nextFloat() * 0.014f),
                sizeDp = 6.5f + layer * 2.6f + rng.nextFloat() * 2.8f,
                baseAlpha = 0.36f + layer * 0.10f + rng.nextFloat() * 0.16f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.014f + rng.nextFloat() * 0.018f,
                swayFreq = 0.55f + rng.nextFloat() * 0.65f,
                variant = idx % 5
            )

            AtmosphericVisualEffect.SUNLIGHT_MIST -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = 0.005f + rng.nextFloat() * 0.008f,
                speedY = -0.006f + (rng.nextFloat() - 0.5f) * 0.008f,
                sizeDp = 2.6f + layer * 1.8f + rng.nextFloat() * 1.5f,
                baseAlpha = 0.10f + rng.nextFloat() * 0.16f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.014f + rng.nextFloat() * 0.016f,
                swayFreq = 0.35f + rng.nextFloat() * 0.40f,
                variant = layer
            )

            AtmosphericVisualEffect.DUST_WIND -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = 0.042f + layer * 0.022f + rng.nextFloat() * 0.020f,
                speedY = (rng.nextFloat() - 0.5f) * 0.006f,
                sizeDp = 1.6f + layer * 1.1f + rng.nextFloat() * 0.8f,
                baseAlpha = 0.12f + rng.nextFloat() * 0.20f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.012f + rng.nextFloat() * 0.016f,
                swayFreq = 0.65f + rng.nextFloat() * 0.55f,
                variant = layer
            )

            AtmosphericVisualEffect.FIREFLIES -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = (rng.nextFloat() - 0.5f) * 0.014f,
                speedY = (rng.nextFloat() - 0.5f) * 0.012f,
                sizeDp = 2.2f + rng.nextFloat() * 1.8f,
                baseAlpha = 0.45f + rng.nextFloat() * 0.45f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0.022f + rng.nextFloat() * 0.028f,
                swayFreq = 0.5f + rng.nextFloat() * 0.7f,
                variant = idx % 2
            )

            AtmosphericVisualEffect.STARLIGHT -> ParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = 0.002f + rng.nextFloat() * 0.004f,
                speedY = -0.002f + (rng.nextFloat() - 0.5f) * 0.003f,
                sizeDp = 1.4f + layer * 0.9f + rng.nextFloat() * 0.8f,
                baseAlpha = 0.28f + rng.nextFloat() * 0.52f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmp = 0f,
                swayFreq = 0.9f + rng.nextFloat() * 1.6f,
                variant = idx % 3
            )
        }
    }
}

private fun wrap01(v: Float): Float {
    val m = v % 1f
    return if (m < 0f) m + 1f else m
}

private fun DrawScope.drawSnow(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    layerAlpha: Float
) {
    val w = size.width
    val h = size.height
    for (s in seeds) {
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec + sin(elapsedSec * s.swayFreq + s.phase) * s.swayAmp)
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec)
        val pos = Offset(xFrac * w, yFrac * h)
        val r = s.sizeDp.dp.toPx()
        val alpha = (s.baseAlpha * layerAlpha).coerceIn(0f, 1f)

        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.26f),
            radius = r * 2.1f,
            center = pos
        )
        drawCircle(
            color = Color(0xFFF4F8FF).copy(alpha = alpha),
            radius = r,
            center = pos
        )
    }
}

private fun DrawScope.drawEmbers(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    accent: Color,
    layerAlpha: Float
) {
    val w = size.width
    val h = size.height
    val warmGold = Color(0xFFFFD180)
    val warmOrange = lerp(Color(0xFFFF6E2E), accent, 0.35f)

    for (s in seeds) {
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec)
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec + sin(elapsedSec * s.swayFreq + s.phase) * s.swayAmp)
        val topFade = (yFrac / 0.22f).coerceIn(0f, 1f)
        val bottomFade = ((1f - yFrac) / 0.08f).coerceIn(0f, 1f)
        val flicker = 0.55f + 0.45f * sin(elapsedSec * (s.swayFreq * 2.2f) + s.phase)
        val alpha = (s.baseAlpha * topFade * bottomFade * flicker * layerAlpha).coerceIn(0f, 1f)
        if (alpha <= 0.01f) continue

        val pos = Offset(xFrac * w, yFrac * h)
        val r = s.sizeDp.dp.toPx()
        val coreColor = if (s.variant == 0) warmGold else warmOrange

        drawCircle(
            color = warmOrange.copy(alpha = alpha * 0.30f),
            radius = r * 3.0f,
            center = pos
        )
        drawCircle(
            color = coreColor.copy(alpha = alpha),
            radius = r,
            center = pos
        )
    }
}

private fun DrawScope.drawRain(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    layerAlpha: Float
) {
    val w = size.width
    val h = size.height
    val rainTint = Color(0xFFDCEBFF)

    for (s in seeds) {
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec)
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec)
        val lenPx = s.sizeDp.dp.toPx()
        val start = Offset(xFrac * w, yFrac * h)
        val end = Offset(start.x + lenPx * 0.18f, start.y + lenPx)
        val alpha = (s.baseAlpha * layerAlpha).coerceIn(0f, 1f)

        drawLine(
            color = rainTint.copy(alpha = alpha),
            start = start,
            end = end,
            strokeWidth = (1.2f + s.variant * 0.35f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun buildHeartUnitPath(): Path = Path().apply {
    // Symmetrical smooth heart centered around (0, 0), spanning approx -1..1
    moveTo(0f, 0.88f)
    cubicTo(-0.22f, 0.68f, -1.0f, 0.18f, -1.0f, -0.34f)
    cubicTo(-1.0f, -0.78f, -0.62f, -0.96f, -0.28f, -0.82f)
    cubicTo(-0.10f, -0.74f, 0f, -0.56f, 0f, -0.44f)
    cubicTo(0f, -0.56f, 0.10f, -0.74f, 0.28f, -0.82f)
    cubicTo(0.62f, -0.96f, 1.0f, -0.78f, 1.0f, -0.34f)
    cubicTo(1.0f, 0.18f, 0.22f, 0.68f, 0f, 0.88f)
    close()
}

private fun buildLeafUnitPath(): Path = Path().apply {
    // Pointed botanical leaf centered around (0, 0), spanning -1..1 in X and -0.52..0.52 in Y
    moveTo(-1.0f, 0f)
    cubicTo(-0.45f, -0.56f, 0.38f, -0.52f, 1.0f, 0f)
    cubicTo(0.38f, 0.52f, -0.45f, 0.56f, -1.0f, 0f)
    close()
}

private val LEAF_PALETTE = listOf(
    Color(0xFF40916C),
    Color(0xFF52B788),
    Color(0xFF74C69D),
    Color(0xFF95D5B2),
    Color(0xFFD4A351),
    Color(0xFFE09F3E)
)

private val HEART_BASE_COLORS = listOf(
    Color(0xFFFF4D79),
    Color(0xFFFF7597),
    Color(0xFFFF9EB5),
    Color(0xFFFFC2D1)
)

private val PETAL_BASE_COLORS = listOf(
    Color(0xFFFFD8E4),
    Color(0xFFFFF1D6),
    Color(0xFFC8F5D4)
)

private fun DrawScope.drawHearts(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    accent: Color,
    layerAlpha: Float,
    unitPath: Path
) {
    val w = size.width
    val h = size.height
    val accentHeart = lerp(Color(0xFFFF6B8B), accent, 0.25f)

    for (s in seeds) {
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec)
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec + sin(elapsedSec * s.swayFreq + s.phase) * s.swayAmp)
        val topFade = (yFrac / 0.18f).coerceIn(0f, 1f)
        val bottomFade = ((1f - yFrac) / 0.12f).coerceIn(0f, 1f)
        val pulse = 0.82f + 0.18f * sin(elapsedSec * (s.swayFreq * 1.9f) + s.phase)
        val alpha = (s.baseAlpha * topFade * bottomFade * pulse * layerAlpha).coerceIn(0f, 1f)
        if (alpha <= 0.01f) continue

        val cx = xFrac * w
        val cy = yFrac * h
        val r = s.sizeDp.dp.toPx() * (0.94f + 0.08f * pulse)
        val tiltDeg = sin(elapsedSec * (s.swayFreq * 1.1f) + s.phase) * 16f
        val idx = s.variant % 5
        val baseColor = if (idx < HEART_BASE_COLORS.size) HEART_BASE_COLORS[idx] else accentHeart

        drawCircle(
            color = baseColor.copy(alpha = alpha * 0.18f),
            radius = r * 1.9f,
            center = Offset(cx, cy)
        )
        withTransform({
            translate(left = cx, top = cy)
            rotate(degrees = tiltDeg, pivot = Offset.Zero)
            scale(scaleX = r, scaleY = r, pivot = Offset.Zero)
        }) {
            drawPath(
                path = unitPath,
                color = baseColor.copy(alpha = alpha)
            )
        }
    }
}

private fun DrawScope.drawLeaves(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    layerAlpha: Float,
    unitPath: Path
) {
    val w = size.width
    val h = size.height

    for (s in seeds) {
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec + sin(elapsedSec * s.swayFreq + s.phase) * s.swayAmp)
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec)
        val topFade = (yFrac / 0.08f).coerceIn(0f, 1f)
        val bottomFade = ((1f - yFrac) / 0.10f).coerceIn(0f, 1f)
        val alpha = (s.baseAlpha * topFade * bottomFade * layerAlpha).coerceIn(0f, 1f)
        if (alpha <= 0.01f) continue

        val cx = xFrac * w
        val cy = yFrac * h
        val r = s.sizeDp.dp.toPx()
        val flutter = 0.48f + 0.52f * abs(cos(elapsedSec * (s.swayFreq * 1.6f) + s.phase))
        val angleDeg = (elapsedSec * (26f + s.variant * 5f) + s.phase * 57f) + sin(elapsedSec * 1.3f + s.phase) * 32f
        val baseColor = LEAF_PALETTE[s.variant % LEAF_PALETTE.size]
        val veinColor = lerp(baseColor, Color(0xFFFFF8E6), 0.38f).copy(alpha = alpha * 0.65f)

        withTransform({
            translate(left = cx, top = cy)
            rotate(degrees = angleDeg, pivot = Offset.Zero)
            scale(scaleX = r, scaleY = r * flutter, pivot = Offset.Zero)
        }) {
            drawPath(
                path = unitPath,
                color = baseColor.copy(alpha = alpha)
            )
            drawLine(
                color = veinColor,
                start = Offset(-0.82f, 0f),
                end = Offset(0.76f, 0f),
                strokeWidth = 0.07f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawPetals(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    accent: Color,
    layerAlpha: Float
) {
    val w = size.width
    val h = size.height
    val accentPetal = lerp(Color(0xFFFFDCE6), accent, 0.30f)

    for (s in seeds) {
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec + sin(elapsedSec * s.swayFreq + s.phase) * s.swayAmp)
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec)
        val cx = xFrac * w
        val cy = yFrac * h
        val rx = s.sizeDp.dp.toPx()
        val ry = rx * 0.56f
        val angleDeg = (elapsedSec * 38f + s.phase * 57f) + sin(elapsedSec * 1.4f + s.phase) * 28f
        val alpha = (s.baseAlpha * layerAlpha).coerceIn(0f, 1f)
        val idx = s.variant % 4
        val baseColor = if (idx < PETAL_BASE_COLORS.size) PETAL_BASE_COLORS[idx] else accentPetal
        val petalColor = baseColor.copy(alpha = alpha)

        withTransform({
            rotate(degrees = angleDeg, pivot = Offset(cx, cy))
        }) {
            drawOval(
                color = petalColor,
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
        }
    }
}

private fun DrawScope.drawSunlightMist(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    layerAlpha: Float
) {
    val w = size.width
    val h = size.height
    val warmMote = Color(0xFFFFF3D6)

    for (s in seeds) {
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec + sin(elapsedSec * s.swayFreq + s.phase) * s.swayAmp)
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec + cos(elapsedSec * s.swayFreq * 0.8f + s.phase) * s.swayAmp * 0.6f)
        val pulse = 0.65f + 0.35f * sin(elapsedSec * 0.9f + s.phase)
        val alpha = (s.baseAlpha * pulse * layerAlpha).coerceIn(0f, 1f)
        val pos = Offset(xFrac * w, yFrac * h)
        val r = s.sizeDp.dp.toPx()

        drawCircle(
            color = warmMote.copy(alpha = alpha * 0.35f),
            radius = r * 2.4f,
            center = pos
        )
        drawCircle(
            color = warmMote.copy(alpha = alpha),
            radius = r * 0.85f,
            center = pos
        )
    }
}

private fun DrawScope.drawDustWind(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    accent: Color,
    layerAlpha: Float
) {
    val w = size.width
    val h = size.height
    val dustColor = lerp(Color(0xFFF5D8A8), accent, 0.28f)

    for (s in seeds) {
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec)
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec + sin(elapsedSec * s.swayFreq + s.phase) * s.swayAmp)
        val edgeFade = (sin(xFrac * PI.toFloat())).coerceIn(0f, 1f)
        val alpha = (s.baseAlpha * (0.4f + 0.6f * edgeFade) * layerAlpha).coerceIn(0f, 1f)
        val pos = Offset(xFrac * w, yFrac * h)
        val r = s.sizeDp.dp.toPx()

        drawCircle(
            color = dustColor.copy(alpha = alpha * 0.28f),
            radius = r * 2.2f,
            center = pos
        )
        drawCircle(
            color = dustColor.copy(alpha = alpha),
            radius = r * 0.8f,
            center = pos
        )
    }
}

private fun DrawScope.drawFireflies(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    accent: Color,
    layerAlpha: Float
) {
    val w = size.width
    val h = size.height
    val warmGlow = lerp(Color(0xFFFFE07D), accent, 0.35f)
    val coolGlow = lerp(Color(0xFF9DF7D6), accent, 0.45f)

    for (s in seeds) {
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec + sin(elapsedSec * s.swayFreq + s.phase) * s.swayAmp)
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec + cos(elapsedSec * (s.swayFreq * 0.85f) + s.phase) * s.swayAmp)
        val pulse = 0.20f + 0.80f * (0.5f + 0.5f * sin(elapsedSec * 1.8f + s.phase))
        val alpha = (s.baseAlpha * pulse * layerAlpha).coerceIn(0f, 1f)
        val pos = Offset(xFrac * w, yFrac * h)
        val r = s.sizeDp.dp.toPx()
        val color = if (s.variant == 0) warmGlow else coolGlow

        drawCircle(
            color = color.copy(alpha = alpha * 0.16f),
            radius = r * 4.5f,
            center = pos
        )
        drawCircle(
            color = color.copy(alpha = alpha * 0.42f),
            radius = r * 2.1f,
            center = pos
        )
        drawCircle(
            color = Color(0xFFFFFBE6).copy(alpha = alpha),
            radius = r * 0.72f,
            center = pos
        )
    }
}

private fun DrawScope.drawStarlight(
    seeds: List<ParticleSeed>,
    elapsedSec: Float,
    accent: Color,
    layerAlpha: Float
) {
    val w = size.width
    val h = size.height
    val starPalette = listOf(
        Color.White,
        Color(0xFFD6E4FF),
        lerp(Color(0xFFE0D4FF), accent, 0.40f)
    )

    for (s in seeds) {
        val xFrac = wrap01(s.x0 + s.speedX * elapsedSec)
        val yFrac = wrap01(s.y0 + s.speedY * elapsedSec)
        val twinkle = 0.22f + 0.78f * (0.5f + 0.5f * sin(elapsedSec * s.swayFreq + s.phase))
        val alpha = (s.baseAlpha * twinkle * layerAlpha).coerceIn(0f, 1f)
        val pos = Offset(xFrac * w, yFrac * h)
        val r = s.sizeDp.dp.toPx()
        val tint = starPalette[s.variant % starPalette.size]

        drawCircle(
            color = tint.copy(alpha = alpha * 0.25f),
            radius = r * 2.8f,
            center = pos
        )
        drawCircle(
            color = tint.copy(alpha = alpha),
            radius = r * 0.75f,
            center = pos
        )
        if (s.variant == 0 && twinkle > 0.65f) {
            val arm = r * 2.6f * twinkle
            val stroke = 0.9.dp.toPx()
            drawLine(
                color = tint.copy(alpha = alpha * 0.75f),
                start = Offset(pos.x - arm, pos.y),
                end = Offset(pos.x + arm, pos.y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint.copy(alpha = alpha * 0.75f),
                start = Offset(pos.x, pos.y - arm),
                end = Offset(pos.x, pos.y + arm),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}
