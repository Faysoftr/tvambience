package com.faysoft.tvambience.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faysoft.tvambience.player.AmbienceViewModel
import com.faysoft.tvambience.ui.home.HomeScreen
import com.faysoft.tvambience.ui.player.PlayerScreen
import com.faysoft.tvambience.ui.theme.TvAmbienceTheme

@Composable
fun TvAmbienceApp(
    viewModel: AmbienceViewModel = viewModel()
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lastHomeSelection by viewModel.lastHomeSelection.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val isPlayingScene = uiState.currentScene != null && uiState.isPlaying

    // Keep TV screen awake while playing an ambience scene
    DisposableEffect(isPlayingScene) {
        val window = (context as? Activity)?.window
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

    TvAmbienceTheme {
        if (uiState.currentScene == null) {
            HomeScreen(
                catalog = catalog,
                lastSelection = lastHomeSelection,
                onSceneSelected = { scene -> viewModel.openScene(scene) },
                onStartCategorySlideshow = { categoryId -> viewModel.openCategorySlideshow(categoryId) }
            )
        } else {
            PlayerScreen(
                uiState = uiState,
                videoPlayer = viewModel.playerEngine.videoPlayer,
                onClose = viewModel::closePlayer,
                onPreviousScene = viewModel::previousScene,
                onNextScene = viewModel::nextScene,
                onTogglePlayPause = viewModel::togglePlayPause,
                onToggleSlideshow = viewModel::toggleSlideshow,
                onCycleSlideshowInterval = viewModel::cycleSlideshowInterval,
                onSelectAudioMode = viewModel::setAudioMode,
                onAdjustAmbienceVolume = viewModel::adjustAmbienceVolume,
                onAdjustMusicVolume = viewModel::adjustMusicVolume,
                onPreviousMusicTrack = viewModel::previousMusicTrack,
                onToggleMusicPlayPause = viewModel::toggleMusicPlayPause,
                onNextMusicTrack = viewModel::nextMusicTrack,
                onCycleSleepTimer = viewModel::cycleSleepTimer,
                onToggleClock = viewModel::toggleClock
            )
        }
    }
}
