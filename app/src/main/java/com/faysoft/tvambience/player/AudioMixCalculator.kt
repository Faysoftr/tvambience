package com.faysoft.tvambience.player

import com.faysoft.tvambience.data.model.AudioMode
import kotlin.math.roundToInt

object AudioMixCalculator {

    fun resolveModeForScene(
        requested: AudioMode,
        hasAmbience: Boolean,
        hasMusic: Boolean
    ): AudioMode = when (requested) {
        AudioMode.SILENT -> AudioMode.SILENT
        AudioMode.AMBIENCE_ONLY -> when {
            hasAmbience -> AudioMode.AMBIENCE_ONLY
            hasMusic -> AudioMode.MUSIC_ONLY
            else -> AudioMode.SILENT
        }
        AudioMode.MUSIC_ONLY -> when {
            hasMusic -> AudioMode.MUSIC_ONLY
            hasAmbience -> AudioMode.AMBIENCE_ONLY
            else -> AudioMode.SILENT
        }
        AudioMode.BOTH -> when {
            hasAmbience && hasMusic -> AudioMode.BOTH
            hasAmbience -> AudioMode.AMBIENCE_ONLY
            hasMusic -> AudioMode.MUSIC_ONLY
            else -> AudioMode.SILENT
        }
    }

    fun effectiveAmbienceVolume(
        mode: AudioMode,
        volume: Float,
        hasAmbience: Boolean
    ): Float {
        if (!hasAmbience) return 0f
        return when (mode) {
            AudioMode.AMBIENCE_ONLY, AudioMode.BOTH -> volume.coerceIn(0f, 1f)
            AudioMode.SILENT, AudioMode.MUSIC_ONLY -> 0f
        }
    }

    fun effectiveMusicVolume(
        mode: AudioMode,
        volume: Float,
        hasMusic: Boolean
    ): Float {
        if (!hasMusic) return 0f
        return when (mode) {
            AudioMode.MUSIC_ONLY, AudioMode.BOTH -> volume.coerceIn(0f, 1f)
            AudioMode.SILENT, AudioMode.AMBIENCE_ONLY -> 0f
        }
    }

    fun stepVolume(current: Float, delta: Float): Float {
        val clamped = (current + delta).coerceIn(0f, 1f)
        return (clamped * 20f).roundToInt() / 20f
    }

    fun stepChannelVolume(
        currentVolume: Float,
        currentlyActive: Boolean,
        delta: Float
    ): Float? {
        if (!currentlyActive) {
            if (delta <= 0f) return null
            return stepVolume(0f, delta).coerceAtLeast(0.1f)
        }
        return stepVolume(currentVolume, delta)
    }

    fun stepMusicTrackIndex(currentIndex: Int, delta: Int, trackCount: Int): Int {
        if (trackCount <= 0) return 0
        val normalizedCurrent = ((currentIndex % trackCount) + trackCount) % trackCount
        return ((normalizedCurrent + delta) % trackCount + trackCount) % trackCount
    }

    fun toggleMusicInMode(
        current: AudioMode,
        hasAmbience: Boolean,
        hasMusic: Boolean
    ): AudioMode {
        if (!hasMusic) {
            return resolveModeForScene(current, hasAmbience, hasMusic = false)
        }
        val toggled = when (current) {
            AudioMode.BOTH -> AudioMode.AMBIENCE_ONLY
            AudioMode.MUSIC_ONLY -> AudioMode.SILENT
            AudioMode.AMBIENCE_ONLY -> AudioMode.BOTH
            AudioMode.SILENT -> AudioMode.MUSIC_ONLY
        }
        return resolveModeForScene(toggled, hasAmbience, hasMusic = true)
    }
}
