package com.faysoft.tvambience.player

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.faysoft.tvambience.data.model.MusicTrack
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType

class AmbiencePlayerEngine(context: Context) {

    val videoPlayer: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        repeatMode = Player.REPEAT_MODE_ONE
        volume = 0f
        videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
    }

    private val ambiencePlayer: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        repeatMode = Player.REPEAT_MODE_ONE
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                .build(),
            /* handleAudioFocus = */ false
        )
    }

    private val musicPlayer: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        repeatMode = Player.REPEAT_MODE_ONE
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            /* handleAudioFocus = */ false
        )
    }

    private var currentSceneId: String? = null
    private var currentAmbienceUri: String? = null
    private var currentMusicUri: String? = null

    fun loadScene(scene: SceneItem, state: PlayerUiState) {
        currentSceneId = scene.id

        // 1. Visual channel (video or cleared when IMAGE)
        if (scene.visualType == VisualType.VIDEO) {
            videoPlayer.setMediaItem(MediaItem.fromUri(scene.visualUri))
            videoPlayer.prepare()
            videoPlayer.volume = 0f
            videoPlayer.playWhenReady = state.isPlaying
        } else {
            videoPlayer.stop()
            videoPlayer.clearMediaItems()
        }

        // 2. Ambience SFX channel
        val ambienceUri = scene.ambienceAudioUri
        if (!ambienceUri.isNullOrBlank()) {
            currentAmbienceUri = ambienceUri
            ambiencePlayer.setMediaItem(MediaItem.fromUri(ambienceUri))
            ambiencePlayer.prepare()
        } else {
            currentAmbienceUri = null
            ambiencePlayer.stop()
            ambiencePlayer.clearMediaItems()
        }

        // 3. Music channel
        val track = state.activeMusicTrack
        if (track != null) {
            currentMusicUri = track.assetUri
            musicPlayer.setMediaItem(MediaItem.fromUri(track.assetUri))
            musicPlayer.prepare()
        } else {
            currentMusicUri = null
            musicPlayer.stop()
            musicPlayer.clearMediaItems()
        }

        applyPlaybackAndVolumes(state)
    }

    /**
     * Switches to an image scene while keeping already-loaded ambience/music playing seamlessly
     * without clicks or restarts during slideshow transitions.
     */
    fun transitionToImagePreservingAudio(scene: SceneItem, state: PlayerUiState) {
        currentSceneId = scene.id
        videoPlayer.stop()
        videoPlayer.clearMediaItems()

        if (currentAmbienceUri == null && !scene.ambienceAudioUri.isNullOrBlank()) {
            currentAmbienceUri = scene.ambienceAudioUri
            ambiencePlayer.setMediaItem(MediaItem.fromUri(scene.ambienceAudioUri))
            ambiencePlayer.prepare()
        }

        if (currentMusicUri == null) {
            val track = state.activeMusicTrack
            if (track != null) {
                currentMusicUri = track.assetUri
                musicPlayer.setMediaItem(MediaItem.fromUri(track.assetUri))
                musicPlayer.prepare()
            }
        }

        applyPlaybackAndVolumes(state)
    }

    fun switchMusicTrack(track: MusicTrack, state: PlayerUiState) {
        if (currentMusicUri != track.assetUri) {
            currentMusicUri = track.assetUri
            musicPlayer.setMediaItem(MediaItem.fromUri(track.assetUri))
            musicPlayer.prepare()
        }
        applyPlaybackAndVolumes(state)
    }

    fun applyPlaybackAndVolumes(state: PlayerUiState) {
        val scene = state.currentScene ?: return
        val effectiveAmbience = AudioMixCalculator.effectiveAmbienceVolume(
            mode = state.audioMode,
            volume = state.ambienceVolume,
            hasAmbience = scene.hasAmbienceAudio
        )
        val effectiveMusic = AudioMixCalculator.effectiveMusicVolume(
            mode = state.audioMode,
            volume = state.musicVolume,
            hasMusic = scene.hasMusic
        )

        if (scene.visualType == VisualType.VIDEO) {
            videoPlayer.playWhenReady = state.isPlaying
        }

        val hasLoadedAmbience = currentAmbienceUri != null
        ambiencePlayer.volume = effectiveAmbience
        ambiencePlayer.playWhenReady = state.isPlaying && hasLoadedAmbience && effectiveAmbience > 0f

        val hasLoadedMusic = currentMusicUri != null
        musicPlayer.volume = effectiveMusic
        musicPlayer.playWhenReady = state.isPlaying && hasLoadedMusic && effectiveMusic > 0f
    }

    fun stopAll() {
        currentSceneId = null
        currentAmbienceUri = null
        currentMusicUri = null
        videoPlayer.stop()
        videoPlayer.clearMediaItems()
        ambiencePlayer.stop()
        ambiencePlayer.clearMediaItems()
        musicPlayer.stop()
        musicPlayer.clearMediaItems()
    }

    fun onPause() {
        videoPlayer.playWhenReady = false
        ambiencePlayer.playWhenReady = false
        musicPlayer.playWhenReady = false
    }

    fun onResume(state: PlayerUiState) {
        if (currentSceneId != null) {
            applyPlaybackAndVolumes(state)
        }
    }

    fun release() {
        videoPlayer.release()
        ambiencePlayer.release()
        musicPlayer.release()
    }
}
