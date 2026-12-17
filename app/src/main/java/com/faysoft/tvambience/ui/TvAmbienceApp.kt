package com.faysoft.tvambience.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.faysoft.tvambience.player.PlayerUiState
import com.faysoft.tvambience.ui.home.HomeScreen
import com.faysoft.tvambience.ui.locale.LocaleHelper
import com.faysoft.tvambience.ui.player.PlayerScreen
import com.faysoft.tvambience.ui.theme.TvAmbienceTheme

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

        TvAmbienceTheme {
            AnimatedContent(
                targetState = uiState.currentScene != null,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 400)) togetherWith
                        fadeOut(tween(durationMillis = 300))
                },
                label = "home_player_transition"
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
                        onCycleSlideshowInterval = viewModel::cycleSlideshowInterval,
                        onSelectAudioMode = viewModel::setAudioMode,
                        onAdjustAmbienceVolume = viewModel::adjustAmbienceVolume,
                        onAdjustMusicVolume = viewModel::adjustMusicVolume,
                        onSelectMusicTrack = viewModel::selectMusicTrack,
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
                        }
                    )
                }
            }
        }
    }
}
