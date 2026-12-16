package com.faysoft.tvambience

import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.player.AudioMixCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioMixCalculatorTest {

    @Test
    fun resolveModeForScene_fallsBackWhenTrackMissing() {
        // Dance scene without ambience SFX cannot stay in AMBIENCE_ONLY or BOTH
        assertEquals(
            AudioMode.MUSIC_ONLY,
            AudioMixCalculator.resolveModeForScene(
                requested = AudioMode.BOTH,
                hasAmbience = false,
                hasMusic = true
            )
        )
        assertEquals(
            AudioMode.MUSIC_ONLY,
            AudioMixCalculator.resolveModeForScene(
                requested = AudioMode.AMBIENCE_ONLY,
                hasAmbience = false,
                hasMusic = true
            )
        )
        assertEquals(
            AudioMode.SILENT,
            AudioMixCalculator.resolveModeForScene(
                requested = AudioMode.BOTH,
                hasAmbience = false,
                hasMusic = false
            )
        )
    }

    @Test
    fun effectiveVolumes_respectAllFourModes() {
        assertEquals(0f, AudioMixCalculator.effectiveAmbienceVolume(AudioMode.SILENT, 0.8f, true), 0.001f)
        assertEquals(0f, AudioMixCalculator.effectiveMusicVolume(AudioMode.SILENT, 0.6f, true), 0.001f)

        assertEquals(0.8f, AudioMixCalculator.effectiveAmbienceVolume(AudioMode.AMBIENCE_ONLY, 0.8f, true), 0.001f)
        assertEquals(0f, AudioMixCalculator.effectiveMusicVolume(AudioMode.AMBIENCE_ONLY, 0.6f, true), 0.001f)

        assertEquals(0f, AudioMixCalculator.effectiveAmbienceVolume(AudioMode.MUSIC_ONLY, 0.8f, true), 0.001f)
        assertEquals(0.6f, AudioMixCalculator.effectiveMusicVolume(AudioMode.MUSIC_ONLY, 0.6f, true), 0.001f)

        assertEquals(0.8f, AudioMixCalculator.effectiveAmbienceVolume(AudioMode.BOTH, 0.8f, true), 0.001f)
        assertEquals(0.6f, AudioMixCalculator.effectiveMusicVolume(AudioMode.BOTH, 0.6f, true), 0.001f)
    }

    @Test
    fun stepVolume_clampsAndRoundsCleanly() {
        assertEquals(0.9f, AudioMixCalculator.stepVolume(0.8f, 0.1f), 0.001f)
        assertEquals(1.0f, AudioMixCalculator.stepVolume(0.95f, 0.1f), 0.001f)
        assertEquals(0.0f, AudioMixCalculator.stepVolume(0.05f, -0.2f), 0.001f)
        assertEquals(0.45f, AudioMixCalculator.stepVolume(0.55f, -0.1f), 0.001f)
    }
}
