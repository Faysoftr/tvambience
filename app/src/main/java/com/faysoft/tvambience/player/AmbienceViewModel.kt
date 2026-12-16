package com.faysoft.tvambience.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.repository.CatalogRepository
import com.faysoft.tvambience.ui.home.HomeSelectionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AmbienceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CatalogRepository(application.applicationContext)
    val playerEngine = AmbiencePlayerEngine(application.applicationContext)

    private val _catalog = MutableStateFlow(repository.getCatalog())
    val catalog: StateFlow<AmbienceCatalog> = _catalog.asStateFlow()

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _lastHomeSelection = MutableStateFlow(HomeSelectionState())
    val lastHomeSelection: StateFlow<HomeSelectionState> = _lastHomeSelection.asStateFlow()

    private var toastJob: Job? = null
    private var sleepJob: Job? = null
    private var slideshowJob: Job? = null

    fun openScene(
        scene: SceneItem,
        showSwitchToast: Boolean = false,
        startSlideshow: Boolean = false
    ) {
        val categoryTitle = repository.getCategoryById(scene.categoryId)?.title.orEmpty()
        val resolvedMode = AudioMixCalculator.resolveModeForScene(
            requested = scene.defaultAudioMode,
            hasAmbience = scene.hasAmbienceAudio,
            hasMusic = scene.hasMusic
        )
        val (imgIdx, imgCount) = repository.getImagePositionInCategory(scene)
        val shouldPlaySlideshow = startSlideshow && scene.visualType == VisualType.IMAGE && imgCount > 1

        val current = _uiState.value
        val nextState = PlayerUiState(
            currentScene = scene,
            currentCategoryTitle = categoryTitle,
            isPlaying = true,
            audioMode = resolvedMode,
            ambienceVolume = if (scene.hasAmbienceAudio) scene.defaultAmbienceVolume.coerceAtLeast(0.15f) else 0f,
            musicVolume = if (scene.hasMusic) scene.defaultMusicVolume.coerceAtLeast(0.15f) else 0f,
            selectedMusicIndex = 0,
            sleepTimerMinutes = current.sleepTimerMinutes,
            sleepRemainingSeconds = current.sleepRemainingSeconds,
            showClock = current.showClock,
            sceneToastText = if (showSwitchToast) "$categoryTitle • ${scene.title}" else null,
            slideshowPlaying = shouldPlaySlideshow,
            slideshowIntervalSeconds = current.slideshowIntervalSeconds,
            categoryImageIndex = imgIdx,
            categoryImageCount = imgCount
        )

        _lastHomeSelection.value = HomeSelectionState(
            categoryId = scene.categoryId,
            sceneId = scene.id,
            isSlideshowCard = startSlideshow
        )
        _uiState.value = nextState
        playerEngine.loadScene(scene, nextState)
        restartSlideshowLoopIfActive()

        if (showSwitchToast) {
            scheduleToastClear()
        }
    }

    fun openCategorySlideshow(categoryId: String) {
        val firstImage = repository.getFirstImageInCategory(categoryId) ?: return
        openScene(firstImage, showSwitchToast = false, startSlideshow = true)
    }

    fun closePlayer() {
        toastJob?.cancel()
        cancelSleepTimer()
        cancelSlideshowLoop()
        playerEngine.stopAll()
        _uiState.update {
            PlayerUiState(
                showClock = it.showClock,
                slideshowIntervalSeconds = it.slideshowIntervalSeconds
            )
        }
    }

    fun nextScene() {
        val state = _uiState.value
        val current = state.currentScene ?: return
        if (state.slideshowPlaying && current.visualType == VisualType.IMAGE) {
            val nextImg = repository.getNextImageSceneInCategory(current) ?: return
            stepImageKeepingAudio(nextImg, showToast = true)
            restartSlideshowLoopIfActive()
            return
        }
        val next = repository.getNextScene(current.id) ?: return
        if (next.id != current.id) {
            if (current.visualType == VisualType.IMAGE && next.visualType == VisualType.IMAGE &&
                current.categoryId == next.categoryId
            ) {
                stepImageKeepingAudio(next, showToast = true)
            } else {
                openScene(next, showSwitchToast = true, startSlideshow = false)
            }
        }
    }

    fun previousScene() {
        val state = _uiState.value
        val current = state.currentScene ?: return
        if (state.slideshowPlaying && current.visualType == VisualType.IMAGE) {
            val prevImg = repository.getPreviousImageSceneInCategory(current) ?: return
            stepImageKeepingAudio(prevImg, showToast = true)
            restartSlideshowLoopIfActive()
            return
        }
        val prev = repository.getPreviousScene(current.id) ?: return
        if (prev.id != current.id) {
            if (current.visualType == VisualType.IMAGE && prev.visualType == VisualType.IMAGE &&
                current.categoryId == prev.categoryId
            ) {
                stepImageKeepingAudio(prev, showToast = true)
            } else {
                openScene(prev, showSwitchToast = true, startSlideshow = false)
            }
        }
    }

    fun toggleSlideshow() {
        val state = _uiState.value
        val current = state.currentScene ?: return

        if (current.visualType == VisualType.VIDEO) {
            val firstImage = repository.getFirstImageInCategory(current.categoryId) ?: return
            val (imgIdx, imgCount) = repository.getImagePositionInCategory(firstImage)
            val updated = state.copy(
                currentScene = firstImage,
                slideshowPlaying = imgCount > 1,
                categoryImageIndex = imgIdx,
                categoryImageCount = imgCount,
                isPlaying = true
            )
            _lastHomeSelection.value = HomeSelectionState(
                categoryId = firstImage.categoryId,
                sceneId = firstImage.id,
                isSlideshowCard = imgCount > 1
            )
            _uiState.value = updated
            playerEngine.transitionToImagePreservingAudio(firstImage, updated)
            restartSlideshowLoopIfActive()
            return
        }

        if (state.categoryImageCount <= 1) return
        val nextPlaying = !state.slideshowPlaying
        _uiState.update { it.copy(slideshowPlaying = nextPlaying) }
        restartSlideshowLoopIfActive()
    }

    fun cycleSlideshowInterval() {
        val nextInterval = when (_uiState.value.slideshowIntervalSeconds) {
            10 -> 15
            15 -> 30
            30 -> 60
            else -> 10
        }
        _uiState.update { it.copy(slideshowIntervalSeconds = nextInterval) }
        restartSlideshowLoopIfActive()
    }

    fun togglePlayPause() {
        _uiState.update { state ->
            val updated = state.copy(isPlaying = !state.isPlaying)
            playerEngine.applyPlaybackAndVolumes(updated)
            updated
        }
        restartSlideshowLoopIfActive()
    }

    fun setAudioMode(requested: AudioMode) {
        _uiState.update { state ->
            val scene = state.currentScene ?: return@update state
            val resolved = AudioMixCalculator.resolveModeForScene(
                requested = requested,
                hasAmbience = scene.hasAmbienceAudio,
                hasMusic = scene.hasMusic
            )
            val updated = state.copy(
                audioMode = resolved,
                ambienceVolume = if (resolved == AudioMode.AMBIENCE_ONLY || resolved == AudioMode.BOTH) {
                    state.ambienceVolume.coerceAtLeast(0.2f)
                } else {
                    state.ambienceVolume
                },
                musicVolume = if (resolved == AudioMode.MUSIC_ONLY || resolved == AudioMode.BOTH) {
                    state.musicVolume.coerceAtLeast(0.2f)
                } else {
                    state.musicVolume
                }
            )
            playerEngine.applyPlaybackAndVolumes(updated)
            updated
        }
    }

    fun adjustAmbienceVolume(delta: Float) {
        _uiState.update { state ->
            val scene = state.currentScene ?: return@update state
            if (!scene.hasAmbienceAudio) return@update state

            val newVol = AudioMixCalculator.stepVolume(state.ambienceVolume, delta)
            val nextMode = when {
                newVol <= 0f && state.audioMode == AudioMode.BOTH -> AudioMode.MUSIC_ONLY
                newVol <= 0f && state.audioMode == AudioMode.AMBIENCE_ONLY -> AudioMode.SILENT
                newVol > 0f && state.audioMode == AudioMode.SILENT -> AudioMode.AMBIENCE_ONLY
                newVol > 0f && state.audioMode == AudioMode.MUSIC_ONLY -> AudioMode.BOTH
                else -> state.audioMode
            }
            val updated = state.copy(
                ambienceVolume = newVol,
                audioMode = AudioMixCalculator.resolveModeForScene(
                    nextMode,
                    scene.hasAmbienceAudio,
                    scene.hasMusic
                )
            )
            playerEngine.applyPlaybackAndVolumes(updated)
            updated
        }
    }

    fun adjustMusicVolume(delta: Float) {
        _uiState.update { state ->
            val scene = state.currentScene ?: return@update state
            if (!scene.hasMusic) return@update state

            val newVol = AudioMixCalculator.stepVolume(state.musicVolume, delta)
            val nextMode = when {
                newVol <= 0f && state.audioMode == AudioMode.BOTH -> AudioMode.AMBIENCE_ONLY
                newVol <= 0f && state.audioMode == AudioMode.MUSIC_ONLY -> AudioMode.SILENT
                newVol > 0f && state.audioMode == AudioMode.SILENT -> AudioMode.MUSIC_ONLY
                newVol > 0f && state.audioMode == AudioMode.AMBIENCE_ONLY -> AudioMode.BOTH
                else -> state.audioMode
            }
            val updated = state.copy(
                musicVolume = newVol,
                audioMode = AudioMixCalculator.resolveModeForScene(
                    nextMode,
                    scene.hasAmbienceAudio,
                    scene.hasMusic
                )
            )
            playerEngine.applyPlaybackAndVolumes(updated)
            updated
        }
    }

    fun cycleMusicTrack() {
        nextMusicTrack()
    }

    fun nextMusicTrack() {
        stepMusicTrack(1)
    }

    fun previousMusicTrack() {
        stepMusicTrack(-1)
    }

    private fun stepMusicTrack(delta: Int) {
        _uiState.update { state ->
            val scene = state.currentScene ?: return@update state
            if (scene.musicTracks.size <= 1) return@update state
            val nextIdx = AudioMixCalculator.stepMusicTrackIndex(
                currentIndex = state.selectedMusicIndex,
                delta = delta,
                trackCount = scene.musicTracks.size
            )
            val nextMode = if (state.audioMode == AudioMode.SILENT || state.audioMode == AudioMode.AMBIENCE_ONLY) {
                AudioMixCalculator.resolveModeForScene(
                    if (state.audioMode == AudioMode.AMBIENCE_ONLY) AudioMode.BOTH else AudioMode.MUSIC_ONLY,
                    scene.hasAmbienceAudio,
                    scene.hasMusic
                )
            } else {
                state.audioMode
            }
            val updated = state.copy(
                selectedMusicIndex = nextIdx,
                audioMode = nextMode,
                isPlaying = true,
                musicVolume = state.musicVolume.coerceAtLeast(0.25f)
            )
            updated.activeMusicTrack?.let { playerEngine.switchMusicTrack(it, updated) }
            updated
        }
        restartSlideshowLoopIfActive()
    }

    fun toggleMusicPlayPause() {
        _uiState.update { state ->
            val scene = state.currentScene ?: return@update state
            if (!scene.hasMusic) return@update state

            val nextMode = if (!state.isPlaying) {
                if (state.musicActive) {
                    state.audioMode
                } else {
                    AudioMixCalculator.toggleMusicInMode(
                        current = state.audioMode,
                        hasAmbience = scene.hasAmbienceAudio,
                        hasMusic = scene.hasMusic
                    )
                }
            } else {
                AudioMixCalculator.toggleMusicInMode(
                    current = state.audioMode,
                    hasAmbience = scene.hasAmbienceAudio,
                    hasMusic = scene.hasMusic
                )
            }

            val musicWillBeActive = nextMode == AudioMode.MUSIC_ONLY || nextMode == AudioMode.BOTH
            val updated = state.copy(
                isPlaying = if (!state.isPlaying) true else state.isPlaying,
                audioMode = nextMode,
                musicVolume = if (musicWillBeActive) state.musicVolume.coerceAtLeast(0.25f) else state.musicVolume
            )
            playerEngine.applyPlaybackAndVolumes(updated)
            updated
        }
        restartSlideshowLoopIfActive()
    }

    fun cycleSleepTimer() {
        val nextMinutes = when (_uiState.value.sleepTimerMinutes) {
            null -> 30
            30 -> 60
            60 -> 120
            else -> null
        }
        sleepJob?.cancel()
        if (nextMinutes == null) {
            _uiState.update { it.copy(sleepTimerMinutes = null, sleepRemainingSeconds = null) }
            return
        }
        _uiState.update {
            it.copy(
                sleepTimerMinutes = nextMinutes,
                sleepRemainingSeconds = nextMinutes * 60
            )
        }
        sleepJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val remaining = _uiState.value.sleepRemainingSeconds ?: break
                if (remaining <= 1) {
                    closePlayer()
                    break
                } else {
                    _uiState.update { it.copy(sleepRemainingSeconds = remaining - 1) }
                }
            }
        }
    }

    fun toggleClock() {
        _uiState.update { it.copy(showClock = !it.showClock) }
    }

    fun onAppPause() {
        cancelSlideshowLoop()
        playerEngine.onPause()
    }

    fun onAppResume() {
        playerEngine.onResume(_uiState.value)
        restartSlideshowLoopIfActive()
    }

    private fun stepImageKeepingAudio(target: SceneItem, showToast: Boolean) {
        val (imgIdx, imgCount) = repository.getImagePositionInCategory(target)
        val updated = _uiState.value.copy(
            currentScene = target,
            categoryImageIndex = imgIdx,
            categoryImageCount = imgCount,
            sceneToastText = if (showToast) "${_uiState.value.currentCategoryTitle} • ${target.title}" else null
        )
        _lastHomeSelection.update { prev ->
            if (prev.categoryId == target.categoryId && prev.isSlideshowCard) {
                prev
            } else {
                HomeSelectionState(
                    categoryId = target.categoryId,
                    sceneId = target.id,
                    isSlideshowCard = false
                )
            }
        }
        _uiState.value = updated
        playerEngine.transitionToImagePreservingAudio(target, updated)
        if (showToast) {
            scheduleToastClear()
        }
    }

    private fun restartSlideshowLoopIfActive() {
        cancelSlideshowLoop()
        val state = _uiState.value
        val scene = state.currentScene ?: return
        if (!state.slideshowPlaying || !state.isPlaying || scene.visualType != VisualType.IMAGE) return
        if (state.categoryImageCount <= 1) return

        slideshowJob = viewModelScope.launch {
            while (true) {
                val intervalMs = _uiState.value.slideshowIntervalSeconds * 1000L
                delay(intervalMs)
                val current = _uiState.value
                if (!current.slideshowPlaying || !current.isPlaying) break
                val activeScene = current.currentScene ?: break
                val nextImage = repository.getNextImageSceneInCategory(activeScene) ?: break
                if (nextImage.id != activeScene.id) {
                    stepImageKeepingAudio(nextImage, showToast = false)
                }
            }
        }
    }

    private fun cancelSlideshowLoop() {
        slideshowJob?.cancel()
        slideshowJob = null
    }

    private fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
    }

    private fun scheduleToastClear() {
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2500L)
            _uiState.update { it.copy(sceneToastText = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playerEngine.release()
    }
}
