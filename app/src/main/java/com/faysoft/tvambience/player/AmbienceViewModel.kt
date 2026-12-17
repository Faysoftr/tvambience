package com.faysoft.tvambience.player

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.faysoft.tvambience.billing.DonationBillingManager
import com.faysoft.tvambience.billing.DonationTier
import com.faysoft.tvambience.billing.DonationUiState
import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.preferences.AppLanguage
import com.faysoft.tvambience.data.preferences.PreferenceListHelper
import com.faysoft.tvambience.data.preferences.SharedPreferencesUserStore
import com.faysoft.tvambience.data.preferences.UserPreferencesState
import com.faysoft.tvambience.data.preferences.UserPreferencesStore
import com.faysoft.tvambience.data.repository.CatalogRepository
import com.faysoft.tvambience.data.repository.RemoteCatalogFetcher
import com.faysoft.tvambience.ui.home.HomeCatalogOrganizer
import com.faysoft.tvambience.ui.home.HomeMood
import com.faysoft.tvambience.ui.home.HomeSelectionState
import com.faysoft.tvambience.ui.locale.LocaleHelper
import com.faysoft.tvambience.ui.player.AtmosphericEffectMode
import com.faysoft.tvambience.ui.player.AtmosphericEffectResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.random.Random

class AmbienceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CatalogRepository(application.applicationContext)
    private val prefsStore: UserPreferencesStore = SharedPreferencesUserStore(application.applicationContext)
    val playerEngine = AmbiencePlayerEngine(application.applicationContext)

    private val _catalog = MutableStateFlow(repository.getCatalog())
    val catalog: StateFlow<AmbienceCatalog> = _catalog.asStateFlow()

    private val _userPrefs = MutableStateFlow(prefsStore.load())
    val userPrefs: StateFlow<UserPreferencesState> = _userPrefs.asStateFlow()

    private val _selectedMood = MutableStateFlow(HomeMood.ALL)
    val selectedMood: StateFlow<HomeMood> = _selectedMood.asStateFlow()

    private val initialPrefs = _userPrefs.value
    private val _uiState = MutableStateFlow(
        PlayerUiState(
            showClock = initialPrefs.showClock,
            clockStyle = initialPrefs.clockStyle,
            slideshowIntervalSeconds = initialPrefs.slideshowIntervalSeconds,
            dimmerLevel = initialPrefs.dimmerLevel,
            atmosphericEffectMode = initialPrefs.atmosphericEffectMode
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _lastHomeSelection = MutableStateFlow(HomeSelectionState())
    val lastHomeSelection: StateFlow<HomeSelectionState> = _lastHomeSelection.asStateFlow()

    private val donationBillingManager = DonationBillingManager(
        context = application.applicationContext,
        initialDonationCount = initialPrefs.donationCount,
        onDonationCompleted = {
            viewModelScope.launch(Dispatchers.Main) {
                recordCompletedDonation()
            }
        }
    )
    val donationUiState: StateFlow<DonationUiState> = donationBillingManager.uiState

    private var toastJob: Job? = null
    private var sleepJob: Job? = null
    private var slideshowJob: Job? = null
    private var appliedLangCode: String? = null

    @Volatile
    private var lastRemoteFetchAttemptMs: Long = 0L

    @Volatile
    private var lastKnownOnline: Boolean = false

    init {
        val initLangCode = LocaleHelper.resolveEffectiveCode(initialPrefs.languageTag)
        val initLocalizedCtx = LocaleHelper.createLocalizedContext(
            application.applicationContext,
            LocaleHelper.resolveEffectiveLocale(initialPrefs.languageTag)
        )
        applyLocalization(initLangCode, initLocalizedCtx)
        refreshRemoteCatalog(force = true)
    }

    fun prepareDonations() {
        donationBillingManager.connectAndLoadProducts()
    }

    fun launchDonation(activity: Activity, tier: DonationTier) {
        donationBillingManager.launchPurchase(activity, tier)
    }

    fun resetDonationStatus() {
        donationBillingManager.resetTransientStatus()
    }

    private fun recordCompletedDonation() {
        var nextCount = 0
        updateAndSavePrefs { prefs ->
            nextCount = prefs.donationCount + 1
            prefs.copy(donationCount = nextCount)
        }
        donationBillingManager.updateDonationCount(nextCount)
    }

    fun refreshRemoteCatalog(force: Boolean = false) {
        val appCtx = getApplication<Application>().applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val online = RemoteCatalogFetcher.isOnline(appCtx)
            val now = System.currentTimeMillis()
            if (!force &&
                online == lastKnownOnline &&
                lastRemoteFetchAttemptMs > 0L &&
                (now - lastRemoteFetchAttemptMs) < REMOTE_REFRESH_COOLDOWN_MS
            ) {
                return@launch
            }
            lastKnownOnline = online
            lastRemoteFetchAttemptMs = now

            if (!online) {
                withContext(Dispatchers.Main) {
                    repository.updateRemoteCatalog(null, isOnline = false)
                    publishUpdatedCatalogIfChanged()
                }
                return@launch
            }

            val cached = RemoteCatalogFetcher.loadCachedPayload(appCtx)
            if (cached != null) {
                withContext(Dispatchers.Main) {
                    repository.updateRemoteCatalog(cached, isOnline = true)
                    publishUpdatedCatalogIfChanged()
                }
            }

            val latest = RemoteCatalogFetcher.fetchLatest(appCtx)
            withContext(Dispatchers.Main) {
                repository.updateRemoteCatalog(latest ?: cached, isOnline = true)
                publishUpdatedCatalogIfChanged()
            }
        }
    }

    private fun publishUpdatedCatalogIfChanged() {
        val nextCatalog = repository.getCatalog()
        if (_catalog.value == nextCatalog) return
        _catalog.value = nextCatalog
        val currentScene = _uiState.value.currentScene ?: return
        val updatedScene = repository.getSceneById(currentScene.id) ?: currentScene
        val updatedCategory = repository.getCategoryById(updatedScene.categoryId)
        val (imgIdx, imgCount) = repository.getImagePositionInCategory(updatedScene)
        val nextPreload = computeNextPreloadUri(updatedScene, imgCount)
        _uiState.update { state ->
            state.copy(
                currentScene = updatedScene,
                currentCategoryTitle = updatedCategory?.title ?: state.currentCategoryTitle,
                currentCategoryIconKey = updatedCategory?.iconKey ?: state.currentCategoryIconKey,
                currentCategoryScenes = updatedCategory?.scenes ?: state.currentCategoryScenes,
                categoryImageIndex = imgIdx,
                categoryImageCount = imgCount,
                nextPreloadImageUri = nextPreload
            )
        }
    }

    fun stepLanguage(delta: Int) {
        val current = AppLanguage.fromTag(_userPrefs.value.languageTag)
        val next = AppLanguage.step(current, delta)
        updateAndSavePrefs { it.copy(languageTag = next.tag) }
    }

    fun applyLocalization(langCode: String, localizedContext: Context) {
        if (appliedLangCode == langCode) return
        appliedLangCode = langCode
        repository.updateLocalization(langCode, localizedContext)
        _catalog.value = repository.getCatalog()

        val currentScene = _uiState.value.currentScene ?: return
        val localizedScene = repository.getSceneById(currentScene.id) ?: currentScene
        val localizedCategory = repository.getCategoryById(localizedScene.categoryId)
        val (imgIdx, imgCount) = repository.getImagePositionInCategory(localizedScene)
        val nextPreload = computeNextPreloadUri(localizedScene, imgCount)
        _uiState.update { state ->
            state.copy(
                currentScene = localizedScene,
                currentCategoryTitle = localizedCategory?.title ?: state.currentCategoryTitle,
                currentCategoryIconKey = localizedCategory?.iconKey ?: state.currentCategoryIconKey,
                currentCategoryScenes = localizedCategory?.scenes ?: state.currentCategoryScenes,
                categoryImageIndex = imgIdx,
                categoryImageCount = imgCount,
                nextPreloadImageUri = nextPreload
            )
        }
    }

    fun setSelectedMood(mood: HomeMood) {
        _selectedMood.value = mood
    }

    fun openScene(
        scene: SceneItem,
        showSwitchToast: Boolean = false,
        startSlideshow: Boolean = false,
        sourceCategoryId: String = scene.categoryId
    ) {
        val category = repository.getCategoryById(scene.categoryId)
        val categoryTitle = category?.title.orEmpty()
        val categoryIconKey = category?.iconKey.orEmpty()
        val categoryScenes = category?.scenes.orEmpty()
        val prefsSnapshot = _userPrefs.value
        val requestedMode = if (prefsSnapshot.hasCustomAudioPrefs) {
            prefsSnapshot.preferredAudioMode
        } else {
            scene.defaultAudioMode
        }
        val resolvedMode = AudioMixCalculator.resolveModeForScene(
            requested = requestedMode,
            hasAmbience = scene.hasAmbienceAudio,
            hasMusic = scene.hasMusic
        )
        val (imgIdx, imgCount) = repository.getImagePositionInCategory(scene)
        val shouldPlaySlideshow = startSlideshow && scene.visualType == VisualType.IMAGE && imgCount > 1
        val nextPreloadUri = computeNextPreloadUri(scene, imgCount)

        recordRecentScene(scene.id)

        val current = _uiState.value
        val prefs = _userPrefs.value
        val ambienceVol = if (!scene.hasAmbienceAudio) {
            0f
        } else if (prefs.hasCustomAudioPrefs) {
            if (resolvedMode == AudioMode.AMBIENCE_ONLY || resolvedMode == AudioMode.BOTH) {
                prefs.preferredAmbienceVolume.coerceAtLeast(0.15f)
            } else {
                prefs.preferredAmbienceVolume.coerceIn(0f, 1f)
            }
        } else {
            scene.defaultAmbienceVolume.coerceAtLeast(0.15f)
        }
        val musicVol = if (!scene.hasMusic) {
            0f
        } else if (prefs.hasCustomAudioPrefs) {
            if (resolvedMode == AudioMode.MUSIC_ONLY || resolvedMode == AudioMode.BOTH) {
                prefs.preferredMusicVolume.coerceAtLeast(0.15f)
            } else {
                prefs.preferredMusicVolume.coerceIn(0f, 1f)
            }
        } else {
            scene.defaultMusicVolume.coerceAtLeast(0.15f)
        }
        val nextState = PlayerUiState(
            currentScene = scene,
            currentCategoryTitle = categoryTitle,
            currentCategoryIconKey = categoryIconKey,
            currentCategoryScenes = categoryScenes,
            nextPreloadImageUri = nextPreloadUri,
            isPlaying = true,
            isFavorite = scene.id in prefs.favoriteSceneIds,
            audioMode = resolvedMode,
            ambienceVolume = ambienceVol,
            musicVolume = musicVol,
            selectedMusicIndex = 0,
            sleepTimerMinutes = current.sleepTimerMinutes,
            sleepRemainingSeconds = current.sleepRemainingSeconds,
            showClock = current.showClock,
            clockStyle = current.clockStyle,
            dimmerLevel = current.dimmerLevel,
            atmosphericEffectMode = current.atmosphericEffectMode,
            sceneToastText = if (showSwitchToast) "$categoryTitle • ${scene.title}" else null,
            slideshowPlaying = shouldPlaySlideshow,
            slideshowIntervalSeconds = current.slideshowIntervalSeconds,
            categoryImageIndex = imgIdx,
            categoryImageCount = imgCount
        )

        _lastHomeSelection.value = HomeSelectionState(
            categoryId = sourceCategoryId,
            sceneId = scene.id,
            isSlideshowCard = startSlideshow
        )
        _uiState.value = nextState
        playerEngine.loadScene(scene, nextState)
        restartSlideshowLoopIfActive()
        if (nextState.sleepTimerMinutes != null && sleepJob == null) {
            startSleepCountdownLoop()
        }

        if (showSwitchToast) {
            scheduleToastClear()
        }
    }

    fun openCategorySlideshow(categoryId: String) {
        val firstImage = repository.getFirstImageInCategory(categoryId) ?: return
        openScene(
            scene = firstImage,
            showSwitchToast = false,
            startSlideshow = true,
            sourceCategoryId = categoryId
        )
    }

    fun openRandomAmbience() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val excludeId = _uiState.value.currentScene?.id ?: _lastHomeSelection.value.sceneId
        val picked = HomeCatalogOrganizer.pickSurpriseScene(
            catalog = _catalog.value,
            excludeSceneId = excludeId,
            hourOfDay = hour,
            randomIndex = { bound -> if (bound <= 1) 0 else Random.nextInt(bound) }
        ) ?: return

        val categoryImageCount = repository.getCategoryById(picked.categoryId)
            ?.scenes
            ?.count { it.visualType == VisualType.IMAGE }
            ?: 0

        openScene(
            scene = picked,
            showSwitchToast = true,
            startSlideshow = picked.visualType == VisualType.IMAGE && categoryImageCount > 1,
            sourceCategoryId = picked.categoryId
        )
    }

    fun selectSceneInPlayer(scene: SceneItem) {
        val current = _uiState.value.currentScene
        if (current != null && current.id == scene.id) return

        if (current != null &&
            current.visualType == VisualType.IMAGE &&
            scene.visualType == VisualType.IMAGE &&
            current.categoryId == scene.categoryId
        ) {
            stepImageKeepingAudio(scene, showToast = true)
            restartSlideshowLoopIfActive()
        } else {
            openScene(scene, showSwitchToast = true, startSlideshow = false)
        }
    }

    fun closePlayer() {
        toastJob?.cancel()
        cancelSleepTimer()
        cancelSlideshowLoop()
        playerEngine.stopAll()
        _uiState.update {
            PlayerUiState(
                showClock = it.showClock,
                clockStyle = it.clockStyle,
                slideshowIntervalSeconds = it.slideshowIntervalSeconds,
                dimmerLevel = it.dimmerLevel,
                atmosphericEffectMode = it.atmosphericEffectMode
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
            val category = repository.getCategoryById(firstImage.categoryId)
            val (imgIdx, imgCount) = repository.getImagePositionInCategory(firstImage)
            val updated = state.copy(
                currentScene = firstImage,
                currentCategoryTitle = category?.title ?: state.currentCategoryTitle,
                currentCategoryIconKey = category?.iconKey ?: state.currentCategoryIconKey,
                currentCategoryScenes = category?.scenes.orEmpty(),
                nextPreloadImageUri = computeNextPreloadUri(firstImage, imgCount),
                isFavorite = firstImage.id in _userPrefs.value.favoriteSceneIds,
                slideshowPlaying = imgCount > 1,
                categoryImageIndex = imgIdx,
                categoryImageCount = imgCount,
                isPlaying = true
            )
            recordRecentScene(firstImage.id)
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
        val nextInterval = PreferenceListHelper.nextSlideshowInterval(_uiState.value.slideshowIntervalSeconds)
        _uiState.update { it.copy(slideshowIntervalSeconds = nextInterval) }
        updateAndSavePrefs { it.copy(slideshowIntervalSeconds = nextInterval) }
        restartSlideshowLoopIfActive()
    }

    fun setPreferredAudioMode(requested: AudioMode) {
        updateAndSavePrefs { PreferenceListHelper.applyDefaultAudioMode(it, requested) }
    }

    fun adjustPreferredAmbienceVolume(delta: Float) {
        updateAndSavePrefs { PreferenceListHelper.adjustDefaultAmbienceVolume(it, delta) }
    }

    fun adjustPreferredMusicVolume(delta: Float) {
        updateAndSavePrefs { PreferenceListHelper.adjustDefaultMusicVolume(it, delta) }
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
        val state = _uiState.value
        val scene = state.currentScene
        if (scene != null) {
            updateAndSavePrefs { prefs ->
                prefs.copy(
                    preferredAudioMode = state.audioMode,
                    preferredAmbienceVolume = if (scene.hasAmbienceAudio) {
                        state.ambienceVolume.coerceIn(0f, 1f)
                    } else {
                        prefs.preferredAmbienceVolume
                    },
                    preferredMusicVolume = if (scene.hasMusic) {
                        state.musicVolume.coerceIn(0f, 1f)
                    } else {
                        prefs.preferredMusicVolume
                    },
                    hasCustomAudioPrefs = true
                )
            }
        }
    }

    fun adjustAmbienceVolume(delta: Float) {
        _uiState.update { state ->
            val scene = state.currentScene ?: return@update state
            if (!scene.hasAmbienceAudio) return@update state

            val newVol = AudioMixCalculator.stepChannelVolume(
                currentVolume = state.ambienceVolume,
                currentlyActive = state.ambienceActive,
                delta = delta
            ) ?: return@update state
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
        val state = _uiState.value
        val scene = state.currentScene
        if (scene != null && scene.hasAmbienceAudio) {
            updateAndSavePrefs { prefs ->
                prefs.copy(
                    preferredAudioMode = state.audioMode,
                    preferredAmbienceVolume = state.ambienceVolume.coerceIn(0f, 1f),
                    hasCustomAudioPrefs = true
                )
            }
        }
    }

    fun adjustMusicVolume(delta: Float) {
        _uiState.update { state ->
            val scene = state.currentScene ?: return@update state
            if (!scene.hasMusic) return@update state

            val newVol = AudioMixCalculator.stepChannelVolume(
                currentVolume = state.musicVolume,
                currentlyActive = state.musicActive,
                delta = delta
            ) ?: return@update state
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
        val state = _uiState.value
        val scene = state.currentScene
        if (scene != null && scene.hasMusic) {
            updateAndSavePrefs { prefs ->
                prefs.copy(
                    preferredAudioMode = state.audioMode,
                    preferredMusicVolume = state.musicVolume.coerceIn(0f, 1f),
                    hasCustomAudioPrefs = true
                )
            }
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

    fun selectMusicTrack(index: Int) {
        _uiState.update { state ->
            val scene = state.currentScene ?: return@update state
            if (index !in scene.musicTracks.indices) return@update state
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
                selectedMusicIndex = index,
                audioMode = nextMode,
                isPlaying = true,
                musicVolume = state.musicVolume.coerceAtLeast(0.25f)
            )
            updated.activeMusicTrack?.let { playerEngine.switchMusicTrack(it, updated) }
            updated
        }
        restartSlideshowLoopIfActive()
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

    fun toggleFavorite(
        sceneId: String,
        addedToast: String? = null,
        removedToast: String? = null
    ) {
        var nowFavorite = false
        updateAndSavePrefs { prefs ->
            val nextFavs = PreferenceListHelper.toggleFavorite(prefs.favoriteSceneIds, sceneId)
            nowFavorite = sceneId in nextFavs
            prefs.copy(favoriteSceneIds = nextFavs)
        }
        if (_uiState.value.currentScene?.id == sceneId) {
            val toast = if (nowFavorite) addedToast else removedToast
            _uiState.update {
                it.copy(
                    isFavorite = nowFavorite,
                    sceneToastText = toast ?: it.sceneToastText
                )
            }
            if (!toast.isNullOrBlank()) {
                scheduleToastClear()
            }
        }
    }

    fun cycleSleepTimer() {
        val nextMinutes = when (_uiState.value.sleepTimerMinutes) {
            null -> 30
            30 -> 60
            60 -> 120
            else -> null
        }
        cancelSleepTimer()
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
        if (_uiState.value.currentScene != null) {
            startSleepCountdownLoop()
        }
    }

    private fun startSleepCountdownLoop() {
        cancelSleepTimer()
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
        val nextShow = !_uiState.value.showClock
        _uiState.update { it.copy(showClock = nextShow) }
        updateAndSavePrefs { it.copy(showClock = nextShow) }
    }

    fun cycleClockMode() {
        val current = _uiState.value
        val (nextShow, nextStyle) = PreferenceListHelper.nextClockMode(
            showClock = current.showClock,
            currentStyle = current.clockStyle
        )
        _uiState.update { it.copy(showClock = nextShow, clockStyle = nextStyle) }
        updateAndSavePrefs { it.copy(showClock = nextShow, clockStyle = nextStyle) }
    }

    fun cycleDimmerLevel() {
        val nextDimmer = PreferenceListHelper.nextDimmerLevel(_uiState.value.dimmerLevel)
        _uiState.update { it.copy(dimmerLevel = nextDimmer) }
        updateAndSavePrefs { it.copy(dimmerLevel = nextDimmer) }
    }

    fun toggleAtmosphericEffect(
        onToast: String? = null,
        offToast: String? = null
    ) {
        val nextMode = AtmosphericEffectResolver.toggleQuick(_uiState.value.atmosphericEffectMode)
        val toast = if (nextMode == AtmosphericEffectMode.OFF) offToast else onToast
        _uiState.update {
            it.copy(
                atmosphericEffectMode = nextMode,
                sceneToastText = toast ?: it.sceneToastText
            )
        }
        updateAndSavePrefs { it.copy(atmosphericEffectMode = nextMode) }
        if (!toast.isNullOrBlank()) {
            scheduleToastClear()
        }
    }

    fun cycleAtmosphericEffect() {
        val nextMode = AtmosphericEffectResolver.nextMode(_uiState.value.atmosphericEffectMode)
        _uiState.update { it.copy(atmosphericEffectMode = nextMode) }
        updateAndSavePrefs { it.copy(atmosphericEffectMode = nextMode) }
    }

    fun onAppPause() {
        cancelSlideshowLoop()
        playerEngine.onPause()
    }

    fun onAppResume() {
        playerEngine.onResume(_uiState.value)
        restartSlideshowLoopIfActive()
        refreshRemoteCatalog()
    }

    private fun stepImageKeepingAudio(target: SceneItem, showToast: Boolean) {
        val (imgIdx, imgCount) = repository.getImagePositionInCategory(target)
        val category = repository.getCategoryById(target.categoryId)
        val nextPreload = computeNextPreloadUri(target, imgCount)

        recordRecentScene(target.id)
        val favIds = _userPrefs.value.favoriteSceneIds

        val updated = _uiState.value.copy(
            currentScene = target,
            currentCategoryTitle = category?.title ?: _uiState.value.currentCategoryTitle,
            currentCategoryIconKey = category?.iconKey ?: _uiState.value.currentCategoryIconKey,
            currentCategoryScenes = category?.scenes ?: _uiState.value.currentCategoryScenes,
            nextPreloadImageUri = nextPreload,
            isFavorite = target.id in favIds,
            categoryImageIndex = imgIdx,
            categoryImageCount = imgCount,
            sceneToastText = if (showToast) "${_uiState.value.currentCategoryTitle} • ${target.title}" else null
        )
        _lastHomeSelection.update { prev ->
            if (prev.categoryId == target.categoryId && prev.isSlideshowCard) {
                prev
            } else if (prev.categoryId.orEmpty().startsWith("_")) {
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

    private fun computeNextPreloadUri(scene: SceneItem, imageCount: Int): String? {
        if (scene.visualType != VisualType.IMAGE || imageCount <= 1) return null
        val next = repository.getNextImageSceneInCategory(scene) ?: return null
        return if (next.id != scene.id) next.visualUri else null
    }

    private fun recordRecentScene(sceneId: String) {
        updateAndSavePrefs { prefs ->
            prefs.copy(recentSceneIds = PreferenceListHelper.recordRecent(prefs.recentSceneIds, sceneId))
        }
    }

    private inline fun updateAndSavePrefs(transform: (UserPreferencesState) -> UserPreferencesState) {
        val updated = transform(_userPrefs.value)
        _userPrefs.value = updated
        prefsStore.save(updated)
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
        donationBillingManager.destroy()
    }

    private companion object {
        const val REMOTE_REFRESH_COOLDOWN_MS = 10L * 60L * 1000L
    }
}
