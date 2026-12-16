package com.faysoft.tvambience.ui.player

import kotlin.math.abs

data class KenBurnsTransform(
    val scale: Float,
    val translationXFraction: Float,
    val translationYFraction: Float
)

object KenBurnsMotion {

    private val xPixelShifts = intArrayOf(0, 3, 5, 6, 4, 2, 0, -3, -5, -6, -4, -2)
    private val yPixelShifts = intArrayOf(0, 2, 4, 3, 1, -2, -4, -3, -1, 2, 4, 1)

    fun computeKenBurns(progress: Float, slideIndex: Int): KenBurnsTransform {
        val p = progress.coerceIn(0f, 1f)
        return when (abs(slideIndex) % 4) {
            0 -> KenBurnsTransform(
                scale = 1.04f + 0.06f * p,
                translationXFraction = -0.014f + 0.028f * p,
                translationYFraction = 0.008f - 0.016f * p
            )

            1 -> KenBurnsTransform(
                scale = 1.10f - 0.06f * p,
                translationXFraction = 0.014f - 0.028f * p,
                translationYFraction = -0.008f + 0.016f * p
            )

            2 -> KenBurnsTransform(
                scale = 1.05f + 0.06f * p,
                translationXFraction = 0.016f - 0.032f * p,
                translationYFraction = 0f
            )

            else -> KenBurnsTransform(
                scale = 1.11f - 0.06f * p,
                translationXFraction = 0f,
                translationYFraction = 0.012f - 0.024f * p
            )
        }
    }

    fun oledPixelShift(minuteTick: Long): Pair<Int, Int> {
        val count = xPixelShifts.size
        val idx = ((minuteTick % count) + count).toInt() % count
        return xPixelShifts[idx] to yPixelShifts[idx]
    }
}
