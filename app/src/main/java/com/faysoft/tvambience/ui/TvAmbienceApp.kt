package com.faysoft.tvambience.ui

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faysoft.tvambience.R
import com.faysoft.tvambience.data.preferences.AppLanguage
import com.faysoft.tvambience.player.AmbienceViewModel
import com.faysoft.tvambience.player.ExternalMusicBridge
import com.faysoft.tvambience.player.PlayerUiState
import com.faysoft.tvambience.ui.home.HomeDonateModal
import com.faysoft.tvambience.ui.home.HomeScreen
import com.faysoft.tvambience.ui.locale.LocaleHelper
import com.faysoft.tvambience.ui.player.PlayerScreen
import com.faysoft.tvambience.ui.theme.TvAmbienceTheme
import com.faysoft.tvambience.ui.theme.parseHexColor

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvAmbienceApp(
    viewModel: AmbienceViewModel = viewModel()
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val selectedMood by viewModel.selectedMood.collectAsStateWithLifecycle()
    val lastHomeSelection by viewModel.lastHomeSelection.collectAsStateWithLifecycle()
    val donationUiState by viewModel.donationUiState.collectAsStateWithLifecycle()
    val showAutoDonateModal by viewModel.showAutoDonateModal.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val activityContext = LocalContext.current
    val isPlayingScene = uiState.currentScene != null && uiState.isPlaying

    val effectiveLangCode = remember(userPrefs.languageTag) {
        LocaleHelper.resolveEffectiveCode(userPrefs.languageTag)
    }
    val effectiveLocale = remember(userPrefs.languageTag) {
        LocaleHelper.resolveEffectiveLocale(userPrefs.languageTag)
    }
    val localizedContext = remember(activityContext, effectiveLocale) {
        LocaleHelper.createLocalizedContext(activityContext, effectiveLocale)
    }

    LaunchedEffect(effectiveLangCode) {
        viewModel.applyLocalization(effectiveLangCode, localizedContext)
    }

    var cachedPlayerState by remember { mutableStateOf<PlayerUiState?>(null) }
    if (uiState.currentScene != null) {
        cachedPlayerState = uiState
    }

    // Keep TV screen awake while playing an ambience scene
    DisposableEffect(isPlayingScene) {
        val window = (activityContext as? Activity)?.window
        if (isPlayingScene) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Pause/resume ExoPlayers cleanly with Activity lifecycle
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppPause()
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalLayoutDirection provides if (AppLanguage.isRtl(effectiveLangCode)) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
    ) {
        val addedToast = stringResource(R.string.player_favorite_added_toast)
        val removedToast = stringResource(R.string.player_favorite_removed_toast)
        val effectOnToast = stringResource(R.string.player_effect_on_toast)
        val effectOffToast = stringResource(R.string.player_effect_off_toast)
        val externalMusicToast = stringResource(R.string.external_music_switched_toast)
        val radioStoppedToast = stringResource(R.string.radio_stopped_toast)

        TvAmbienceTheme {
            val activeAccentHex = uiState.currentScene?.accentHex
                ?: catalog.categories.firstOrNull { it.id == lastHomeSelection.categoryId }?.accentHex
                ?: "#FF9A4A"
            val modalAccent = parseHexColor(activeAccentHex)

            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                targetState = uiState.currentScene != null,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 400)) togetherWith
                        fadeOut(tween(durationMillis = 300))
                },
                label = "home_player_transition",
                modifier = Modifier.focusProperties {
                    canFocus = !showAutoDonateModal
                    enter = { if (showAutoDonateModal) FocusRequester.Cancel else FocusRequester.Default }
                }
            ) { inPlayer ->
                if (!inPlayer) {
                    HomeScreen(
                        catalog = catalog,
                        userPrefs = userPrefs,
                        selectedMood = selectedMood,
                        lastSelection = lastHomeSelection,
                        sleepTimerMinutes = uiState.sleepTimerMinutes,
                        donationUiState = donationUiState,
                        onMoodSelected = viewModel::setSelectedMood,
                        onSceneSelected = { scene, sourceCategoryId ->
                            viewModel.openScene(
                                scene = scene,
                                sourceCategoryId = sourceCategoryId
                            )
                        },
                        onStartCategorySlideshow = { categoryId ->
                            viewModel.openCategorySlideshow(categoryId)
                        },
                        onSurpriseMe = viewModel::openRandomAmbience,
                        onPrepareDonations = viewModel::prepareDonations,
                        onDonateTier = { tier ->
                            (activityContext as? Activity)?.let { activity ->
                                viewModel.launchDonation(activity, tier)
                            }
                        },
                        onDismissDonateModal = viewModel::resetDonationStatus,
                        onSelectDefaultAudioMode = viewModel::setPreferredAudioMode,
                        onAdjustDefaultAmbienceVolume = viewModel::adjustPreferredAmbienceVolume,
                        onAdjustDefaultMusicVolume = viewModel::adjustPreferredMusicVolume,
                        onCycleSlideshowInterval = viewModel::cycleSlideshowInterval,
                        onCycleSleepTimer = viewModel::cycleSleepTimer,
                        onCycleClockMode = viewModel::cycleClockMode,
                        onCycleDimmerLevel = viewModel::cycleDimmerLevel,
                        onCycleAtmosphericEffect = viewModel::cycleAtmosphericEffect,
                        onStepLanguage = viewModel::stepLanguage
                    )
                } else {
                    val activePlayerState = if (uiState.currentScene != null) {
                        uiState
                    } else {
                        cachedPlayerState ?: uiState
                    }
                    PlayerScreen(
                        uiState = activePlayerState,
                        videoPlayer = viewModel.playerEngine.videoPlayer,
                        selectedLanguageTag = userPrefs.languageTag,
                        onClose = viewModel::closePlayer,
                        onPreviousScene = viewModel::previousScene,
                        onNextScene = viewModel::nextScene,
                        onSelectScene = viewModel::selectSceneInPlayer,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onToggleSlideshow = viewModel::toggleSlideshow,
                        onSwitchToVideo = viewModel::switchToCategoryVideo,
                        onCycleSlideshowInterval = viewModel::cycleSlideshowInterval,
                        onSelectAudioMode = viewModel::setAudioMode,
                        onAdjustAmbienceVolume = viewModel::adjustAmbienceVolume,
                        onAdjustMusicVolume = viewModel::adjustMusicVolume,
                        onSelectMusicTrack = viewModel::selectMusicTrack,
                        onOpenRadioDefaults = viewModel::openRadioSearchDefaults,
                        onSearchRadio = viewModel::searchRadioStations,
                        onSelectRadioStation = { station ->
                            viewModel.selectRadioStation(
                                station = station,
                                playingToast = localizedContext.getString(
                                    R.string.radio_playing_toast_fmt,
                                    station.name
                                )
                            )
                        },
                        onStopRadio = {
                            viewModel.stopRadioStation(radioStoppedToast)
                        },
                        onLaunchExternalMusic = { app ->
                            viewModel.prepareForExternalMusic(externalMusicToast)
                            ExternalMusicBridge.launchApp(activityContext, app)
                        },
                        onExternalMediaControl = { keyCode ->
                            viewModel.prepareForExternalMusic(null)
                            ExternalMusicBridge.dispatchMediaKey(activityContext, keyCode)
                        },
                        onCycleSleepTimer = viewModel::cycleSleepTimer,
                        onCycleClockMode = viewModel::cycleClockMode,
                        onCycleDimmerLevel = viewModel::cycleDimmerLevel,
                        onCycleAtmosphericEffect = viewModel::cycleAtmosphericEffect,
                        onStepLanguage = viewModel::stepLanguage,
                        onToggleFavorite = { sceneId ->
                            viewModel.toggleFavorite(
                                sceneId = sceneId,
                                addedToast = addedToast,
                                removedToast = removedToast
                            )
                        },
                        onToggleAtmosphericEffect = {
                            viewModel.toggleAtmosphericEffect(
                                onToast = effectOnToast,
                                offToast = effectOffToast
                            )
                        },
                        isBlockingModalOpen = showAutoDonateModal
                    )
                }
            }

                AnimatedVisibility(
                    visible = showAutoDonateModal,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    BackHandler(enabled = true) {
                        viewModel.dismissAutoDonateModal()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xA604060A)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedVisibility(
                            visible = showAutoDonateModal,
                            enter = fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.94f),
                            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f)
                        ) {
                            HomeDonateModal(
                                donationUiState = donationUiState,
                                accent = modalAccent,
                                onSelectTier = { tier ->
                                    (activityContext as? Activity)?.let { activity ->
                                        viewModel.launchDonation(activity, tier)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
