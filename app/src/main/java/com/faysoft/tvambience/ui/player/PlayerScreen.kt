package com.faysoft.tvambience.ui.player

import android.os.Build
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.faysoft.tvambience.R
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.preferences.ClockStyle
import com.faysoft.tvambience.data.repository.RadioStation
import com.faysoft.tvambience.player.ExternalMusicApp
import com.faysoft.tvambience.player.PlayerUiState
import com.faysoft.tvambience.ui.components.requestFocusSafely
import com.faysoft.tvambience.ui.components.themeNeonGlassSurface
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    videoPlayer: ExoPlayer,
    selectedLanguageTag: String,
    onClose: () -> Unit,
    onPreviousScene: () -> Unit,
    onNextScene: () -> Unit,
    onSelectScene: (SceneItem) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleSlideshow: () -> Unit,
    onSwitchToVideo: () -> Unit,
    onCycleSlideshowInterval: () -> Unit,
    onSelectAudioMode: (AudioMode) -> Unit,
    onAdjustAmbienceVolume: (Float) -> Unit,
    onAdjustMusicVolume: (Float) -> Unit,
    onSelectMusicTrack: (Int) -> Unit,
    onOpenRadioDefaults: () -> Unit,
    onSearchRadio: (String) -> Unit,
    onSelectRadioStation: (RadioStation) -> Unit,
    onStopRadio: () -> Unit,
    onLaunchExternalMusic: (ExternalMusicApp) -> Unit,
    onExternalMediaControl: (Int) -> Unit,
    onCycleSleepTimer: () -> Unit,
    onCycleClockMode: () -> Unit,
    onCycleDimmerLevel: () -> Unit,
    onCycleAtmosphericEffect: () -> Unit,
    onStepLanguage: (Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleAtmosphericEffect: () -> Unit,
    isBlockingModalOpen: Boolean = false
) {
    val scene = uiState.currentScene ?: return
    val targetAccent = parseHexColor(scene.accentHex)
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 500),
        label = "player_theme_accent"
    )
    val context = LocalContext.current

    var overlayMode by remember { mutableStateOf(PlayerOverlayMode.BOTTOM_BAR) }
    var previousOverlayMode by remember { mutableStateOf(PlayerOverlayMode.HIDDEN) }
    var filmstripOpenedFromHidden by remember { mutableStateOf(false) }
    var lastInteractionTick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val hiddenCatcherFocus = remember { FocusRequester() }
    val barPrimaryFocus = remember { FocusRequester() }
    val barSlideshowFocus = remember { FocusRequester() }
    val barAudioMixerBtnFocus = remember { FocusRequester() }
    val barRadioBtnFocus = remember { FocusRequester() }
    val barScenesBtnFocus = remember { FocusRequester() }
    val barSettingsBtnFocus = remember { FocusRequester() }
    val audioDrawerInitialFocus = remember { FocusRequester() }
    val radioModalInitialFocus = remember { FocusRequester() }
    val settingsDrawerInitialFocus = remember { FocusRequester() }
    val filmstripInitialFocus = remember { FocusRequester() }

    fun touchInteraction(nextMode: PlayerOverlayMode = overlayMode) {
        if (nextMode != overlayMode) {
            previousOverlayMode = overlayMode
            overlayMode = nextMode
        }
        lastInteractionTick = System.currentTimeMillis()
    }

    // Preload next slideshow image in memory for seamless crossfades
    LaunchedEffect(uiState.nextPreloadImageUri) {
        val nextUri = uiState.nextPreloadImageUri
        if (!nextUri.isNullOrBlank()) {
            context.imageLoader.enqueue(
                ImageRequest.Builder(context)
                    .data(nextUri)
                    .build()
            )
        }
    }

    // Auto-hide timeout depending on active overlay mode
    LaunchedEffect(overlayMode, lastInteractionTick, isBlockingModalOpen) {
        if (isBlockingModalOpen) return@LaunchedEffect
        val timeoutMs = when (overlayMode) {
            PlayerOverlayMode.HIDDEN,
            PlayerOverlayMode.RADIO_SEARCH -> return@LaunchedEffect
            PlayerOverlayMode.BOTTOM_BAR -> 7000L
            PlayerOverlayMode.AUDIO_MIXER,
            PlayerOverlayMode.SETTINGS,
            PlayerOverlayMode.SCENE_FILMSTRIP -> 14000L
        }
        delay(timeoutMs)
        previousOverlayMode = overlayMode
        overlayMode = PlayerOverlayMode.HIDDEN
    }

    // Clean focus hand-off across all overlay modes
    LaunchedEffect(overlayMode, isBlockingModalOpen) {
        if (isBlockingModalOpen) return@LaunchedEffect
        when (overlayMode) {
            PlayerOverlayMode.HIDDEN -> {
                filmstripOpenedFromHidden = false
                requestFocusSafely(hiddenCatcherFocus)
            }
            PlayerOverlayMode.BOTTOM_BAR -> {
                val target = when (previousOverlayMode) {
                    PlayerOverlayMode.AUDIO_MIXER -> barAudioMixerBtnFocus
                    PlayerOverlayMode.RADIO_SEARCH -> barRadioBtnFocus
                    PlayerOverlayMode.SETTINGS -> barSettingsBtnFocus
                    PlayerOverlayMode.SCENE_FILMSTRIP -> barScenesBtnFocus
                    else -> {
                        if (scene.visualType == VisualType.IMAGE && uiState.categoryImageCount > 1) {
                            barSlideshowFocus
                        } else {
                            barPrimaryFocus
                        }
                    }
                }
                requestFocusSafely(target)
            }
            PlayerOverlayMode.AUDIO_MIXER -> requestFocusSafely(audioDrawerInitialFocus)
            PlayerOverlayMode.RADIO_SEARCH -> requestFocusSafely(radioModalInitialFocus)
            PlayerOverlayMode.SETTINGS -> requestFocusSafely(settingsDrawerInitialFocus)
            PlayerOverlayMode.SCENE_FILMSTRIP -> requestFocusSafely(filmstripInitialFocus)
        }
    }

    BackHandler {
        when (overlayMode) {
            PlayerOverlayMode.AUDIO_MIXER,
            PlayerOverlayMode.RADIO_SEARCH,
            PlayerOverlayMode.SETTINGS -> touchInteraction(PlayerOverlayMode.BOTTOM_BAR)
            PlayerOverlayMode.SCENE_FILMSTRIP -> {
                if (filmstripOpenedFromHidden) {
                    touchInteraction(PlayerOverlayMode.HIDDEN)
                } else {
                    touchInteraction(PlayerOverlayMode.BOTTOM_BAR)
                }
            }
            PlayerOverlayMode.BOTTOM_BAR -> touchInteraction(PlayerOverlayMode.HIDDEN)
            PlayerOverlayMode.HIDDEN -> onClose()
        }
    }

    val isDrawerOpen = overlayMode == PlayerOverlayMode.AUDIO_MIXER ||
        overlayMode == PlayerOverlayMode.RADIO_SEARCH ||
        overlayMode == PlayerOverlayMode.SETTINGS

    val backdropBlurDp by animateDpAsState(
        targetValue = if (isDrawerOpen) 10.dp else 0.dp,
        animationSpec = tween(durationMillis = 280),
        label = "drawer_backdrop_blur"
    )
    val dimmerAlpha by animateFloatAsState(
        targetValue = uiState.dimmerLevel.coerceIn(0f, 0.75f),
        animationSpec = tween(durationMillis = 450),
        label = "night_dimmer_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. Fullscreen Visual Layer (with API 31+ backdrop blur only behind side drawers)
        val visualModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropBlurDp > 0.dp) {
            Modifier.fillMaxSize().blur(backdropBlurDp)
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = visualModifier) {
            if (scene.visualType == VisualType.VIDEO) {
                VideoVisualLayer(videoPlayer = videoPlayer)
            } else {
                CrossfadeKenBurnsImageLayer(
                    scene = scene,
                    isPlaying = uiState.isPlaying,
                    slideIndex = uiState.categoryImageIndex
                )
            }

            val activeVisualEffect = AtmosphericEffectResolver.resolveVisualEffect(
                mode = uiState.atmosphericEffectMode,
                categoryId = scene.categoryId,
                iconKey = uiState.currentCategoryIconKey
            )
            AtmosphericEffectsLayer(
                effect = activeVisualEffect,
                accent = accent,
                isPlaying = uiState.isPlaying,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Night Dimmer Overlay
        if (dimmerAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimmerAlpha))
            )
        }

        // 3. Dim scrim when a centered modal overlay is open for contrast
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(240))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x9905070C))
            )
        }

        // 4. OLED Burn-in Safe Clock Overlay
        val showLargeAmbientClock = uiState.clockStyle == ClockStyle.AMBIENT_LARGE
        val clockAllowed = uiState.showClock &&
            (!showLargeAmbientClock || overlayMode == PlayerOverlayMode.HIDDEN)
        if (clockAllowed) {
            OledSafeClockOverlay(
                clockStyle = uiState.clockStyle,
                sleepRemainingSeconds = uiState.sleepRemainingSeconds,
                accent = accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        top = if (showLargeAmbientClock) 34.dp else 28.dp,
                        end = if (showLargeAmbientClock) 46.dp else 36.dp
                    )
            )
        }

        // 5. Scene Switch / Favorite Brief Toast
        AnimatedVisibility(
            visible = !uiState.sceneToastText.isNullOrBlank() && overlayMode == PlayerOverlayMode.HIDDEN,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 16.dp, start = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .themeNeonGlassSurface(
                        accent = accent,
                        cornerRadius = 14.dp,
                        baseColor = AmbienceColors.GlassBar,
                        tintFraction = 0.14f,
                        glowSpread = 10.dp,
                        glowAlpha = 0.26f
                    )
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = uiState.sceneToastText.orEmpty(),
                    color = AmbienceColors.OnSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 6. Invisible D-Pad Key Catcher when OSD is hidden
        if (overlayMode == PlayerOverlayMode.HIDDEN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(hiddenCatcherFocus)
                    .focusable()
                    .onKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            when (event.nativeKeyEvent.keyCode) {
                                AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                                AndroidKeyEvent.KEYCODE_ENTER,
                                AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
                                AndroidKeyEvent.KEYCODE_DPAD_DOWN,
                                AndroidKeyEvent.KEYCODE_MENU -> {
                                    filmstripOpenedFromHidden = false
                                    touchInteraction(PlayerOverlayMode.BOTTOM_BAR)
                                    true
                                }

                                AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                                    filmstripOpenedFromHidden = true
                                    touchInteraction(PlayerOverlayMode.SCENE_FILMSTRIP)
                                    true
                                }

                                AndroidKeyEvent.KEYCODE_DPAD_LEFT,
                                AndroidKeyEvent.KEYCODE_MEDIA_PREVIOUS,
                                AndroidKeyEvent.KEYCODE_CHANNEL_DOWN -> {
                                    onPreviousScene()
                                    true
                                }

                                AndroidKeyEvent.KEYCODE_DPAD_RIGHT,
                                AndroidKeyEvent.KEYCODE_MEDIA_NEXT,
                                AndroidKeyEvent.KEYCODE_CHANNEL_UP -> {
                                    onNextScene()
                                    true
                                }

                                AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                                AndroidKeyEvent.KEYCODE_SPACE -> {
                                    onTogglePlayPause()
                                    filmstripOpenedFromHidden = false
                                    touchInteraction(PlayerOverlayMode.BOTTOM_BAR)
                                    true
                                }

                                else -> false
                            }
                        } else {
                            false
                        }
                    }
            )
        }

        // 7A. Layer 1 — Minimal Floating Bottom Bar
        AnimatedVisibility(
            visible = overlayMode == PlayerOverlayMode.BOTTOM_BAR,
            enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 3 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 3 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            PlayerMinimalBottomBar(
                uiState = uiState,
                scene = scene,
                accent = accent,
                primaryFocusRequester = barPrimaryFocus,
                slideshowFocusRequester = barSlideshowFocus,
                audioMixerButtonRequester = barAudioMixerBtnFocus,
                radioButtonRequester = barRadioBtnFocus,
                scenesButtonRequester = barScenesBtnFocus,
                settingsButtonRequester = barSettingsBtnFocus,
                onInteraction = { touchInteraction() },
                onPreviousScene = {
                    touchInteraction()
                    onPreviousScene()
                },
                onTogglePlayPause = {
                    touchInteraction()
                    onTogglePlayPause()
                },
                onNextScene = {
                    touchInteraction()
                    onNextScene()
                },
                onToggleSlideshow = {
                    touchInteraction()
                    onToggleSlideshow()
                },
                onSwitchToVideo = {
                    touchInteraction()
                    onSwitchToVideo()
                },
                onOpenAudioMixer = {
                    touchInteraction(PlayerOverlayMode.AUDIO_MIXER)
                },
                onOpenRadioSearch = {
                    onOpenRadioDefaults()
                    touchInteraction(PlayerOverlayMode.RADIO_SEARCH)
                },
                onOpenFilmstrip = {
                    filmstripOpenedFromHidden = false
                    touchInteraction(PlayerOverlayMode.SCENE_FILMSTRIP)
                },
                onOpenSettings = {
                    touchInteraction(PlayerOverlayMode.SETTINGS)
                },
                onToggleFavorite = {
                    touchInteraction()
                    onToggleFavorite(scene.id)
                },
                onToggleAtmosphericEffect = {
                    touchInteraction()
                    onToggleAtmosphericEffect()
                },
                onAdjustAmbienceVolume = { delta ->
                    touchInteraction()
                    onAdjustAmbienceVolume(delta)
                },
                onAdjustMusicVolume = { delta ->
                    touchInteraction()
                    onAdjustMusicVolume(delta)
                },
                onClose = onClose
            )
        }

        // 7B. Layer 2 — Centered Glass Audio & Music Mixer Modal
        AnimatedVisibility(
            visible = overlayMode == PlayerOverlayMode.AUDIO_MIXER,
            enter = fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.94f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            PlayerAudioMixerDrawer(
                uiState = uiState,
                scene = scene,
                accent = accent,
                initialFocusRequester = audioDrawerInitialFocus,
                onInteraction = { touchInteraction() },
                onSelectAudioMode = { mode ->
                    touchInteraction()
                    onSelectAudioMode(mode)
                },
                onAdjustAmbienceVolume = { delta ->
                    touchInteraction()
                    onAdjustAmbienceVolume(delta)
                },
                onAdjustMusicVolume = { delta ->
                    touchInteraction()
                    onAdjustMusicVolume(delta)
                },
                onSelectMusicTrack = { index ->
                    touchInteraction()
                    onSelectMusicTrack(index)
                },
                onOpenRadioSearch = {
                    onOpenRadioDefaults()
                    touchInteraction(PlayerOverlayMode.RADIO_SEARCH)
                },
                onStopRadio = {
                    touchInteraction()
                    onStopRadio()
                },
                onLaunchExternalMusic = { app ->
                    touchInteraction()
                    onLaunchExternalMusic(app)
                },
                onExternalMediaControl = { keyCode ->
                    touchInteraction()
                    onExternalMediaControl(keyCode)
                }
            )
        }

        // 7B-2. Layer 2 — Centered In-App Live Radio & Music Search Modal
        AnimatedVisibility(
            visible = overlayMode == PlayerOverlayMode.RADIO_SEARCH,
            enter = fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.94f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            PlayerRadioSearchModal(
                uiState = uiState,
                accent = accent,
                initialFocusRequester = radioModalInitialFocus,
                onInteraction = { touchInteraction() },
                onSearchRadio = { query ->
                    touchInteraction()
                    onSearchRadio(query)
                },
                onSelectRadioStation = { station ->
                    touchInteraction()
                    onSelectRadioStation(station)
                },
                onStopRadio = {
                    touchInteraction()
                    onStopRadio()
                }
            )
        }

        // 7C. Layer 2 — Centered Glass Settings Modal
        AnimatedVisibility(
            visible = overlayMode == PlayerOverlayMode.SETTINGS,
            enter = fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.94f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            PlayerSettingsDrawer(
                uiState = uiState,
                scene = scene,
                selectedLanguageTag = selectedLanguageTag,
                accent = accent,
                initialFocusRequester = settingsDrawerInitialFocus,
                onInteraction = { touchInteraction() },
                onCycleSlideshowInterval = {
                    touchInteraction()
                    onCycleSlideshowInterval()
                },
                onCycleSleepTimer = {
                    touchInteraction()
                    onCycleSleepTimer()
                },
                onCycleClockMode = {
                    touchInteraction()
                    onCycleClockMode()
                },
                onCycleDimmerLevel = {
                    touchInteraction()
                    onCycleDimmerLevel()
                },
                onCycleAtmosphericEffect = {
                    touchInteraction()
                    onCycleAtmosphericEffect()
                },
                onStepLanguage = { delta ->
                    touchInteraction()
                    onStepLanguage(delta)
                }
            )
        }

        // 7D. Layer 2 — Quick Scene Filmstrip Switcher
        AnimatedVisibility(
            visible = overlayMode == PlayerOverlayMode.SCENE_FILMSTRIP,
            enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 3 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 3 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            PlayerSceneFilmstrip(
                uiState = uiState,
                accent = accent,
                selectedFocusRequester = filmstripInitialFocus,
                onInteraction = { touchInteraction() },
                onSelectScene = { selected ->
                    touchInteraction()
                    onSelectScene(selected)
                }
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoVisualLayer(videoPlayer: ExoPlayer) {
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                isFocusable = false
                isFocusableInTouchMode = false
                player = videoPlayer
            }
        },
        update = { view ->
            if (view.player !== videoPlayer) {
                view.player = videoPlayer
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun CrossfadeKenBurnsImageLayer(
    scene: SceneItem,
    isPlaying: Boolean,
    slideIndex: Int
) {
    AnimatedContent(
        targetState = scene,
        contentKey = { it.id },
        transitionSpec = {
            (fadeIn(tween(durationMillis = 1600, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 1.04f,
                    animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing)
                )) togetherWith
                (fadeOut(tween(durationMillis = 1600, easing = FastOutSlowInEasing)) +
                    scaleOut(
                        targetScale = 0.99f,
                        animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing)
                    ))
        },
        label = "slideshow_crossfade"
    ) { targetScene ->
        var elapsedMs by remember(targetScene.id) { mutableLongStateOf(0L) }

        LaunchedEffect(targetScene.id, isPlaying) {
            if (!isPlaying) return@LaunchedEffect
            var lastNanos = 0L
            while (true) {
                withFrameNanos { now ->
                    if (lastNanos != 0L) {
                        val deltaMs = ((now - lastNanos) / 1_000_000L).coerceIn(0L, 100L)
                        elapsedMs += deltaMs
                    }
                    lastNanos = now
                }
            }
        }

        val cycleDurationMs = 24_000L
        val halfProgress = (elapsedMs % (cycleDurationMs * 2L)).toFloat() / cycleDurationMs.toFloat()
        val progress = if (halfProgress <= 1f) halfProgress else 2f - halfProgress
        val transform = KenBurnsMotion.computeKenBurns(progress, slideIndex)

        AsyncImage(
            model = targetScene.visualUri,
            contentDescription = targetScene.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = transform.scale
                    scaleY = transform.scale
                    translationX = size.width * transform.translationXFraction
                    translationY = size.height * transform.translationYFraction
                }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun OledSafeClockOverlay(
    clockStyle: ClockStyle,
    sleepRemainingSeconds: Int?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val activeLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var minuteTick by remember { mutableLongStateOf(System.currentTimeMillis() / 60_000L) }

    LaunchedEffect(activeLocale) {
        val timeFormatter = SimpleDateFormat("HH:mm", activeLocale)
        val dateFormatter = SimpleDateFormat("d MMMM, EEE", activeLocale)
        while (true) {
            val now = System.currentTimeMillis()
            val date = Date(now)
            timeText = timeFormatter.format(date)
            dateText = dateFormatter.format(date)
            minuteTick = now / 60_000L
            delay(15_000L)
        }
    }

    val (shiftX, shiftY) = KenBurnsMotion.oledPixelShift(minuteTick)
    val animatedShiftX by animateFloatAsState(
        targetValue = shiftX.toFloat(),
        animationSpec = tween(durationMillis = 800),
        label = "oled_shift_x"
    )
    val animatedShiftY by animateFloatAsState(
        targetValue = shiftY.toFloat(),
        animationSpec = tween(durationMillis = 800),
        label = "oled_shift_y"
    )

    val shiftModifier = modifier.offset(
        x = animatedShiftX.dp,
        y = animatedShiftY.dp
    )

    if (clockStyle == ClockStyle.AMBIENT_LARGE) {
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = shiftModifier
        ) {
            Text(
                text = timeText,
                color = AmbienceColors.OnSurface.copy(alpha = 0.90f),
                style = TextStyle(
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Thin,
                    letterSpacing = (-1.5).sp,
                    shadow = Shadow(
                        color = Color(0xAA000000),
                        offset = Offset(0f, 3f),
                        blurRadius = 14f
                    )
                )
            )
            Text(
                text = dateText,
                color = AmbienceColors.OnSurface.copy(alpha = 0.72f),
                style = TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    shadow = Shadow(
                        color = Color(0xAA000000),
                        offset = Offset(0f, 2f),
                        blurRadius = 10f
                    )
                )
            )
            if (sleepRemainingSeconds != null) {
                val mins = (sleepRemainingSeconds + 59) / 60
                Text(
                    text = stringResource(R.string.sleep_remaining_min_fmt, mins),
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = shiftModifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x9E07090E))
                .border(1.dp, AmbienceColors.GlassBorderSubtle, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = timeText,
                color = AmbienceColors.OnSurface,
                fontSize = 28.sp,
                fontWeight = FontWeight.Light
            )
            if (clockStyle == ClockStyle.CORNER_DATE) {
                Text(
                    text = dateText,
                    color = AmbienceColors.SecondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (sleepRemainingSeconds != null) {
                val mins = (sleepRemainingSeconds + 59) / 60
                Text(
                    text = stringResource(R.string.sleep_remaining_min_fmt, mins),
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
