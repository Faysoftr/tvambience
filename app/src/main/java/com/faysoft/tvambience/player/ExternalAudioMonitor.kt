package com.faysoft.tvambience.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

object ExternalAudioDetectionLogic {

    fun shouldAutoMuteOnResume(systemMusicActiveWhileOwnPaused: Boolean): Boolean =
        systemMusicActiveWhileOwnPaused

    fun shouldAutoMuteFromPlaybackConfigs(
        externalMusicCandidateConfigs: Int,
        ownMusicPlaying: Boolean,
        withinOwnTransitionGraceWindow: Boolean,
        systemMusicActive: Boolean = true
    ): Boolean {
        if (withinOwnTransitionGraceWindow || !systemMusicActive) return false
        val expectedOwn = if (ownMusicPlaying) 1 else 0
        return externalMusicCandidateConfigs > expectedOwn
    }
}

class ExternalAudioMonitor(
    context: Context,
    private val isOwnMusicPlaying: () -> Boolean,
    private val onExternalMusicDetected: () -> Unit
) {
    private val audioManager =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Volatile
    private var ownTransitionGraceUntilMs: Long = 0L

    @Volatile
    private var lastTriggerMs: Long = 0L

    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioManager != null) {
            val callback = object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
                    val candidateCount = configs.count { cfg ->
                        val attrs = cfg.audioAttributes
                        attrs.usage == AudioAttributes.USAGE_MEDIA &&
                            attrs.contentType != AudioAttributes.CONTENT_TYPE_SONIFICATION &&
                            attrs.contentType != AudioAttributes.CONTENT_TYPE_MOVIE
                    }
                    val now = SystemClock.elapsedRealtime()
                    val shouldMute = ExternalAudioDetectionLogic.shouldAutoMuteFromPlaybackConfigs(
                        externalMusicCandidateConfigs = candidateCount,
                        ownMusicPlaying = isOwnMusicPlaying(),
                        withinOwnTransitionGraceWindow = now < ownTransitionGraceUntilMs,
                        systemMusicActive = audioManager?.isMusicActive == true
                    )
                    if (shouldMute && (now - lastTriggerMs) > TRIGGER_DEBOUNCE_MS) {
                        lastTriggerMs = now
                        onExternalMusicDetected()
                    }
                }
            }
            playbackCallback = callback
            runCatching {
                audioManager?.registerAudioPlaybackCallback(callback, Handler(Looper.getMainLooper()))
            }
        }
    }

    fun markOwnMusicTransition(graceMs: Long = DEFAULT_GRACE_WINDOW_MS) {
        ownTransitionGraceUntilMs = SystemClock.elapsedRealtime() + graceMs
    }

    fun isExternalMusicActiveWhilePaused(): Boolean =
        ExternalAudioDetectionLogic.shouldAutoMuteOnResume(audioManager?.isMusicActive == true)

    fun release() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioManager != null) {
            playbackCallback?.let { cb ->
                runCatching { audioManager?.unregisterAudioPlaybackCallback(cb) }
            }
        }
        playbackCallback = null
    }

    private companion object {
        const val DEFAULT_GRACE_WINDOW_MS = 3_500L
        const val TRIGGER_DEBOUNCE_MS = 2_000L
    }
}
