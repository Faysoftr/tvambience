package com.faysoft.tvambience.ui.player

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.faysoft.tvambience.R
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.player.PlayerUiState
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    videoPlayer: ExoPlayer,
    onClose: () -> Unit,
    onPreviousScene: () -> Unit,
    onNextScene: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleSlideshow: () -> Unit,
    onCycleSlideshowInterval: () -> Unit,
    onSelectAudioMode: (AudioMode) -> Unit,
    onAdjustAmbienceVolume: (Float) -> Unit,
    onAdjustMusicVolume: (Float) -> Unit,
    onPreviousMusicTrack: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onNextMusicTrack: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onToggleClock: () -> Unit
) {
    val scene = uiState.currentScene ?: return
    val accent = parseHexColor(scene.accentHex)

    var osdVisible by remember { mutableStateOf(true) }
    var lastInteractionTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isAmbienceVolumeFocused by remember { mutableStateOf(false) }
    var isMusicVolumeFocused by remember { mutableStateOf(false) }

    val hiddenCatcherFocus = remember { FocusRequester() }
    val osdVideoFocus = remember { FocusRequester() }
    val osdSlideshowFocus = remember { FocusRequester() }

    fun touchOsd() {
        osdVisible = true
        lastInteractionTick = System.currentTimeMillis()
    }

    // Auto-hide OSD after 6 seconds of inactivity
    LaunchedEffect(osdVisible, lastInteractionTick) {
        if (osdVisible) {
            delay(6000L)
            osdVisible = false
        }
    }

    // Move D-Pad focus cleanly between hidden layer and OSD panel
    LaunchedEffect(osdVisible) {
        if (osdVisible) {
            val target = if (scene.visualType == VisualType.IMAGE && uiState.categoryImageCount > 1) {
                osdSlideshowFocus
            } else {
                osdVideoFocus
            }
            runCatching { target.requestFocus() }
        } else {
            isAmbienceVolumeFocused = false
            isMusicVolumeFocused = false
            runCatching { hiddenCatcherFocus.requestFocus() }
        }
    }

    BackHandler {
        if (osdVisible && (isAmbienceVolumeFocused || isMusicVolumeFocused)) {
            touchOsd()
            val target = if (scene.visualType == VisualType.IMAGE && uiState.categoryImageCount > 1) {
                osdSlideshowFocus
            } else {
                osdVideoFocus
            }
            runCatching { target.requestFocus() }
        } else if (osdVisible) {
            osdVisible = false
        } else {
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. Fullscreen Visual Layer
        if (scene.visualType == VisualType.VIDEO) {
            VideoVisualLayer(videoPlayer = videoPlayer)
        } else {
            CrossfadeKenBurnsImageLayer(
                scene = scene,
                isPlaying = uiState.isPlaying,
                slideIndex = uiState.categoryImageIndex
            )
        }

        // 2. Subtle top-right clock overlay (optional)
        if (uiState.showClock) {
            CornerClockOverlay(
                sleepRemainingSeconds = uiState.sleepRemainingSeconds,
                accent = accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 28.dp, end = 36.dp)
            )
        }

        // 3. Scene switch brief toast
        AnimatedVisibility(
            visible = !uiState.sceneToastText.isNullOrBlank() && !osdVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 28.dp, start = 36.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmbienceColors.GlassBar)
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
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

        // 4. Invisible D-Pad key catcher when OSD is hidden
        if (!osdVisible) {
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
                                AndroidKeyEvent.KEYCODE_DPAD_UP,
                                AndroidKeyEvent.KEYCODE_DPAD_DOWN,
                                AndroidKeyEvent.KEYCODE_MENU -> {
                                    touchOsd()
                                    true
                                }

                                AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                                    onPreviousScene()
                                    true
                                }

                                AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                                    onNextScene()
                                    true
                                }

                                AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                                AndroidKeyEvent.KEYCODE_SPACE -> {
                                    onTogglePlayPause()
                                    touchOsd()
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

        // 5. Auto-hiding bottom Glass Control Bar (OSD)
        AnimatedVisibility(
            visible = osdVisible,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            PlayerOsdPanel(
                uiState = uiState,
                scene = scene,
                accent = accent,
                videoFocusRequester = osdVideoFocus,
                slideshowFocusRequester = osdSlideshowFocus,
                onInteraction = { touchOsd() },
                onClose = onClose,
                onPreviousScene = {
                    touchOsd()
                    onPreviousScene()
                },
                onNextScene = {
                    touchOsd()
                    onNextScene()
                },
                onTogglePlayPause = {
                    touchOsd()
                    onTogglePlayPause()
                },
                onToggleSlideshow = {
                    touchOsd()
                    onToggleSlideshow()
                },
                onCycleSlideshowInterval = {
                    touchOsd()
                    onCycleSlideshowInterval()
                },
                onSelectAudioMode = { mode ->
                    touchOsd()
                    onSelectAudioMode(mode)
                },
                onAdjustAmbienceVolume = { delta ->
                    touchOsd()
                    onAdjustAmbienceVolume(delta)
                },
                onAdjustMusicVolume = { delta ->
                    touchOsd()
                    onAdjustMusicVolume(delta)
                },
                onAmbienceVolumeFocusChanged = { focused ->
                    isAmbienceVolumeFocused = focused
                },
                onMusicVolumeFocusChanged = { focused ->
                    isMusicVolumeFocused = focused
                },
                onPreviousMusicTrack = {
                    touchOsd()
                    onPreviousMusicTrack()
                },
                onToggleMusicPlayPause = {
                    touchOsd()
                    onToggleMusicPlayPause()
                },
                onNextMusicTrack = {
                    touchOsd()
                    onNextMusicTrack()
                },
                onCycleSleepTimer = {
                    touchOsd()
                    onCycleSleepTimer()
                },
                onToggleClock = {
                    touchOsd()
                    onToggleClock()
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
                    initialScale = 1.05f,
                    animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing)
                )) togetherWith
                (fadeOut(tween(durationMillis = 1600, easing = FastOutSlowInEasing)) +
                    scaleOut(
                        targetScale = 0.98f,
                        animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing)
                    ))
        },
        label = "slideshow_crossfade"
    ) { targetScene ->
        val transition = rememberInfiniteTransition(label = "ken_burns_${targetScene.id}")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ken_burns_progress"
        )
        val effective = if (isPlaying) progress else 0.35f
        val dir = if (slideIndex % 2 == 0) 1f else -1f
        val scale = 1.02f + effective * 0.07f
        val tx = (effective - 0.5f) * 34f * dir
        val ty = (0.5f - effective) * 18f * dir

        AsyncImage(
            model = targetScene.visualUri,
            contentDescription = targetScene.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = tx
                    translationY = ty
                }
        )
    }
}

@Composable
private fun CornerClockOverlay(
    sleepRemainingSeconds: Int?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    var timeText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            timeText = formatter.format(Date())
            delay(15000L)
        }
    }

    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x880B0D12))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = timeText,
            color = AmbienceColors.OnSurface,
            fontSize = 26.sp,
            fontWeight = FontWeight.Light
        )
        if (sleepRemainingSeconds != null) {
            val mins = (sleepRemainingSeconds + 59) / 60
            Text(
                text = "Uyku: $mins dk",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlayerOsdPanel(
    uiState: PlayerUiState,
    scene: SceneItem,
    accent: Color,
    videoFocusRequester: FocusRequester,
    slideshowFocusRequester: FocusRequester,
    onInteraction: () -> Unit,
    onClose: () -> Unit,
    onPreviousScene: () -> Unit,
    onNextScene: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleSlideshow: () -> Unit,
    onCycleSlideshowInterval: () -> Unit,
    onSelectAudioMode: (AudioMode) -> Unit,
    onAdjustAmbienceVolume: (Float) -> Unit,
    onAdjustMusicVolume: (Float) -> Unit,
    onAmbienceVolumeFocusChanged: (Boolean) -> Unit,
    onMusicVolumeFocusChanged: (Boolean) -> Unit,
    onPreviousMusicTrack: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onNextMusicTrack: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onToggleClock: () -> Unit
) {
    val headerLabel = buildString {
        append(uiState.currentCategoryTitle.uppercase())
        if (scene.visualType == VisualType.IMAGE && uiState.categoryImageCount > 0) {
            append("  •  RESİM ${uiState.categoryImageIndex} / ${uiState.categoryImageCount}")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.25f to Color(0xBB0B0D12),
                    1.0f to Color(0xEE0B0D12)
                )
            )
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    onInteraction()
                }
                false
            }
            .padding(horizontal = 44.dp, vertical = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AmbienceColors.GlassBar)
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Row 1: Scene info + playback & utility controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerLabel,
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = scene.title,
                        color = AmbienceColors.OnSurface,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OsdIconButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Önceki Sahne",
                        accent = accent,
                        onClick = onPreviousScene
                    )
                    OsdIconButton(
                        icon = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Oynat / Duraklat",
                        accent = accent,
                        modifier = Modifier.focusRequester(videoFocusRequester),
                        onClick = onTogglePlayPause
                    )
                    OsdIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Sonraki Sahne",
                        accent = accent,
                        onClick = onNextScene
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    OsdActionChip(
                        icon = Icons.Rounded.AccessTime,
                        label = stringResource(R.string.clock_toggle),
                        selected = uiState.showClock,
                        accent = accent,
                        onClick = onToggleClock
                    )
                    OsdActionChip(
                        icon = Icons.Rounded.Bedtime,
                        label = if (uiState.sleepTimerMinutes == null) {
                            stringResource(R.string.sleep_timer_off)
                        } else {
                            stringResource(R.string.sleep_timer_minutes, uiState.sleepTimerMinutes)
                        },
                        selected = uiState.sleepTimerMinutes != null,
                        accent = accent,
                        onClick = onCycleSleepTimer
                    )
                    OsdActionChip(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        label = stringResource(R.string.back_to_home),
                        selected = false,
                        accent = accent,
                        onClick = onClose
                    )
                }
            }

            // Row 2: Slideshow Controls (when category has multiple images) + 4 Audio Modes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.categoryImageCount > 1) {
                    OsdActionChip(
                        icon = if (uiState.slideshowPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (uiState.slideshowPlaying) {
                            "${stringResource(R.string.slideshow_playing)} (${uiState.categoryImageIndex}/${uiState.categoryImageCount})"
                        } else {
                            stringResource(R.string.slideshow_play_action)
                        },
                        selected = uiState.slideshowPlaying,
                        accent = accent,
                        modifier = Modifier.focusRequester(slideshowFocusRequester),
                        onClick = onToggleSlideshow
                    )
                    OsdActionChip(
                        icon = Icons.Rounded.AvTimer,
                        label = stringResource(R.string.slideshow_interval_fmt, uiState.slideshowIntervalSeconds),
                        selected = false,
                        accent = accent,
                        onClick = onCycleSlideshowInterval
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                AudioModeChip(
                    icon = Icons.AutoMirrored.Rounded.VolumeOff,
                    label = stringResource(R.string.audio_mode_silent),
                    selected = uiState.audioMode == AudioMode.SILENT,
                    enabled = true,
                    accent = accent,
                    onClick = { onSelectAudioMode(AudioMode.SILENT) }
                )
                AudioModeChip(
                    icon = Icons.Rounded.GraphicEq,
                    label = stringResource(R.string.audio_mode_ambience),
                    selected = uiState.audioMode == AudioMode.AMBIENCE_ONLY,
                    enabled = scene.hasAmbienceAudio,
                    accent = accent,
                    onClick = { onSelectAudioMode(AudioMode.AMBIENCE_ONLY) }
                )
                AudioModeChip(
                    icon = Icons.Rounded.MusicNote,
                    label = stringResource(R.string.audio_mode_music),
                    selected = uiState.audioMode == AudioMode.MUSIC_ONLY,
                    enabled = scene.hasMusic,
                    accent = accent,
                    onClick = { onSelectAudioMode(AudioMode.MUSIC_ONLY) }
                )
                AudioModeChip(
                    icon = Icons.Rounded.LibraryMusic,
                    label = stringResource(R.string.audio_mode_both),
                    selected = uiState.audioMode == AudioMode.BOTH,
                    enabled = scene.hasAmbienceAudio && scene.hasMusic,
                    accent = accent,
                    onClick = { onSelectAudioMode(AudioMode.BOTH) }
                )
            }

            // Row 3: Left-aligned Music Switcher (Prev / Play-Pause / Next) + Compact Volume Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (scene.hasMusic) {
                    MusicControlGroup(
                        trackTitle = uiState.activeMusicTrack?.title.orEmpty(),
                        isMusicPlaying = uiState.musicActive && uiState.isPlaying,
                        canSwitchTrack = scene.musicTracks.size > 1,
                        accent = accent,
                        onPreviousTrack = onPreviousMusicTrack,
                        onTogglePlayPause = onToggleMusicPlayPause,
                        onNextTrack = onNextMusicTrack
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (scene.hasAmbienceAudio) {
                    DpadVolumeBar(
                        icon = Icons.Rounded.GraphicEq,
                        label = scene.ambienceLabel.ifBlank { stringResource(R.string.volume_ambience_default) },
                        volume = uiState.ambienceVolume,
                        active = uiState.ambienceActive,
                        accent = accent,
                        modifier = Modifier.width(210.dp),
                        onFocusChanged = onAmbienceVolumeFocusChanged,
                        onStep = onAdjustAmbienceVolume
                    )
                }

                if (scene.hasMusic) {
                    val trackTitle = uiState.activeMusicTrack?.title
                        ?: stringResource(R.string.volume_music_prefix)
                    DpadVolumeBar(
                        icon = Icons.Rounded.Audiotrack,
                        label = "${stringResource(R.string.volume_music_prefix)}: $trackTitle",
                        volume = uiState.musicVolume,
                        active = uiState.musicActive,
                        accent = accent,
                        modifier = Modifier.width(210.dp),
                        onFocusChanged = onMusicVolumeFocusChanged,
                        onStep = onAdjustMusicVolume
                    )
                }
            }

            Text(
                text = stringResource(R.string.osd_dpad_hint),
                color = AmbienceColors.SecondaryText,
                fontSize = 11.sp
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun OsdIconButton(
    icon: ImageVector,
    contentDescription: String,
    accent: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    buttonSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(buttonSize),
        colors = IconButtonDefaults.colors(
            containerColor = AmbienceColors.GlassChip,
            contentColor = AmbienceColors.OnSurface,
            focusedContainerColor = accent,
            focusedContentColor = Color(0xFF140B04),
            disabledContainerColor = Color(0x551E2534),
            disabledContentColor = Color(0x66A3ACBD)
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize)
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MusicControlGroup(
    trackTitle: String,
    isMusicPlaying: Boolean,
    canSwitchTrack: Boolean,
    accent: Color,
    onPreviousTrack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AmbienceColors.GlassChip)
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 128.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = stringResource(R.string.change_music),
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trackTitle.isNotBlank()) {
                Text(
                    text = trackTitle,
                    color = AmbienceColors.SecondaryText,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OsdIconButton(
                icon = Icons.Rounded.SkipPrevious,
                contentDescription = "Önceki Müzik",
                accent = accent,
                enabled = canSwitchTrack,
                buttonSize = 34.dp,
                iconSize = 18.dp,
                onClick = onPreviousTrack
            )
            OsdIconButton(
                icon = if (isMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Müzik Oynat / Duraklat",
                accent = accent,
                enabled = true,
                buttonSize = 34.dp,
                iconSize = 18.dp,
                onClick = onTogglePlayPause
            )
            OsdIconButton(
                icon = Icons.Rounded.SkipNext,
                contentDescription = "Sonraki Müzik",
                accent = accent,
                enabled = canSwitchTrack,
                buttonSize = 34.dp,
                iconSize = 18.dp,
                onClick = onNextTrack
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun OsdActionChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.25f) else AmbienceColors.GlassChip,
            contentColor = if (selected) accent else AmbienceColors.OnSurface,
            focusedContainerColor = accent,
            focusedContentColor = Color(0xFF140B04)
        ),
        border = ButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    1.dp,
                    if (selected) accent.copy(alpha = 0.8f) else Color(0x22FFFFFF)
                ),
                shape = RoundedCornerShape(10.dp)
            )
        ),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(10.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AudioModeChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.28f) else AmbienceColors.GlassChip,
            contentColor = if (selected) accent else AmbienceColors.OnSurface,
            focusedContainerColor = accent,
            focusedContentColor = Color(0xFF140B04),
            disabledContainerColor = Color(0x551E2534),
            disabledContentColor = Color(0x66A3ACBD)
        ),
        border = ButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    1.dp,
                    if (selected) accent else Color(0x22FFFFFF)
                ),
                shape = RoundedCornerShape(10.dp)
            )
        ),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(10.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DpadVolumeBar(
    icon: ImageVector,
    label: String,
    volume: Float,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onFocusChanged: (Boolean) -> Unit = {},
    onStep: (Float) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val percent = (volume.coerceIn(0f, 1f) * 100f).roundToInt()
    val fillFraction = if (active) volume.coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) Color(0xFF263044) else AmbienceColors.GlassChip)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) accent else Color(0x22FFFFFF),
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged {
                isFocused = it.isFocused
                onFocusChanged(it.isFocused)
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.nativeKeyEvent.keyCode) {
                        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                            onStep(-0.10f)
                            true
                        }

                        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                            onStep(0.10f)
                            true
                        }

                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) accent else AmbienceColors.SecondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    color = AmbienceColors.OnSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (active) "◀ %$percent ▶" else "Kapalı",
                color = if (isFocused) accent else AmbienceColors.SecondaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0x44FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isFocused) accent else accent.copy(alpha = 0.8f))
            )
        }
    }
}
