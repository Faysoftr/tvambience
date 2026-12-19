package com.faysoft.tvambience.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.faysoft.tvambience.TvAmbienceApplication
import com.faysoft.tvambience.data.model.MusicTrack
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.repository.RadioStation

@OptIn(UnstableApi::class)
class AmbiencePlayerEngine(context: Context) {

    private val mediaSourceFactory = DefaultMediaSourceFactory(createSmartDataSourceFactory(context))
    private val liveHttpMediaSourceFactory = DefaultMediaSourceFactory(
        DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setUserAgent("OmniAtmosTV/1.0")
    )

    var onRadioPlaybackError: ((String) -> Unit)? = null

    private var currentSceneId: String? = null
    private var currentAmbienceUri: String? = null
    private var currentMusicUri: String? = null
    private var isLiveRadioLoaded: Boolean = false

    val videoPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(mediaSourceFactory)
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus = */ false
            )
        }

    private val ambiencePlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(mediaSourceFactory)
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                    .build(),
                /* handleAudioFocus = */ false
            )
        }

    private val musicPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(mediaSourceFactory)
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ false
            )
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    if (isLiveRadioLoaded) {
                        isLiveRadioLoaded = false
                        currentMusicUri = null
                        stop()
                        clearMediaItems()
                        onRadioPlaybackError?.invoke(error.errorCodeName)
                    }
                }
            })
        }

    private fun createSmartDataSourceFactory(context: Context): DataSource.Factory {
        val appCtx = context.applicationContext
        val localFactory = DefaultDataSource.Factory(appCtx)
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setUserAgent("OmniAtmosTV/1.0")
        val cachedHttpFactory = CacheDataSource.Factory()
            .setCache(TvAmbienceApplication.getMediaCache(appCtx))
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        return DataSource.Factory {
            RoutingDataSource(
                localDelegate = localFactory.createDataSource(),
                remoteDelegate = cachedHttpFactory.createDataSource()
            )
        }
    }

    private class RoutingDataSource(
        private val localDelegate: DataSource,
        private val remoteDelegate: DataSource
    ) : DataSource {
        private var active: DataSource? = null

        override fun addTransferListener(transferListener: TransferListener) {
            localDelegate.addTransferListener(transferListener)
            remoteDelegate.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val scheme = dataSpec.uri.scheme?.lowercase()
            val delegate = if (scheme == "http" || scheme == "https") remoteDelegate else localDelegate
            active = delegate
            return delegate.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            active?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT

        override fun getUri(): Uri? = active?.uri

        override fun getResponseHeaders(): Map<String, List<String>> =
            active?.responseHeaders ?: emptyMap()

        override fun close() {
            try {
                active?.close()
            } finally {
                active = null
            }
        }
    }

    fun isOwnMusicCurrentlyPlaying(): Boolean =
        musicPlayer.playWhenReady && currentMusicUri != null && musicPlayer.volume > 0f

    fun playRadioStation(station: RadioStation, state: PlayerUiState) {
        isLiveRadioLoaded = true
        currentMusicUri = station.streamUrl
        musicPlayer.repeatMode = Player.REPEAT_MODE_OFF
        musicPlayer.setMediaSource(
            liveHttpMediaSourceFactory.createMediaSource(MediaItem.fromUri(station.streamUrl))
        )
        musicPlayer.prepare()
        applyPlaybackAndVolumes(state)
    }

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

        // 3. Music channel (skip while external music active; preserve live radio across theme switches)
        if (state.externalMusicDetected) {
            stopMusicChannel()
            applyPlaybackAndVolumes(state)
            return
        }

        val radio = state.activeRadioStation
        if (radio != null) {
            if (isLiveRadioLoaded && currentMusicUri == radio.streamUrl) {
                applyPlaybackAndVolumes(state)
            } else {
                playRadioStation(radio, state)
            }
            return
        }

        isLiveRadioLoaded = false
        musicPlayer.repeatMode = Player.REPEAT_MODE_ONE
        val track = state.activeMusicTrack
        if (track != null) {
            currentMusicUri = track.assetUri
            musicPlayer.setMediaItem(MediaItem.fromUri(track.assetUri))
            musicPlayer.prepare()
        } else {
            stopMusicChannel()
        }

        applyPlaybackAndVolumes(state)
    }

    fun stopMusicChannel() {
        isLiveRadioLoaded = false
        currentMusicUri = null
        musicPlayer.repeatMode = Player.REPEAT_MODE_ONE
        musicPlayer.stop()
        musicPlayer.clearMediaItems()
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

        if (currentMusicUri == null && !state.externalMusicDetected) {
            val radio = state.activeRadioStation
            if (radio != null) {
                playRadioStation(radio, state)
                return
            }
            val track = state.activeMusicTrack
            if (track != null) {
                currentMusicUri = track.assetUri
                musicPlayer.setMediaItem(MediaItem.fromUri(track.assetUri))
                musicPlayer.prepare()
            }
        }

        applyPlaybackAndVolumes(state)
    }

    fun transitionToVideoPreservingAudio(scene: SceneItem, state: PlayerUiState) {
        currentSceneId = scene.id
        videoPlayer.setMediaItem(MediaItem.fromUri(scene.visualUri))
        videoPlayer.prepare()
        videoPlayer.volume = 0f
        videoPlayer.playWhenReady = state.isPlaying

        if (currentAmbienceUri == null && !scene.ambienceAudioUri.isNullOrBlank()) {
            currentAmbienceUri = scene.ambienceAudioUri
            ambiencePlayer.setMediaItem(MediaItem.fromUri(scene.ambienceAudioUri))
            ambiencePlayer.prepare()
        }

        if (currentMusicUri == null && !state.externalMusicDetected) {
            val radio = state.activeRadioStation
            if (radio != null) {
                playRadioStation(radio, state)
                return
            }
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
        val wasLiveRadio = isLiveRadioLoaded
        isLiveRadioLoaded = false
        musicPlayer.repeatMode = Player.REPEAT_MODE_ONE
        if (wasLiveRadio || currentMusicUri != track.assetUri) {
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
            hasMusic = state.hasAnyMusicSource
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
        isLiveRadioLoaded = false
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
