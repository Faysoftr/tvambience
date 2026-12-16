package com.faysoft.tvambience.ui.player

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.faysoft.tvambience.R
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.MusicTrack
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.preferences.AppLanguage
import com.faysoft.tvambience.data.preferences.ClockStyle
import com.faysoft.tvambience.player.PlayerUiState
import com.faysoft.tvambience.ui.components.TvPivotBringIntoViewSpec
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.contrastingOnAccent
import com.faysoft.tvambience.ui.theme.parseHexColor
import kotlin.math.roundToInt

enum class PlayerOverlayMode {
    HIDDEN,
    BOTTOM_BAR,
    AUDIO_MIXER,
    SETTINGS,
    SCENE_FILMSTRIP
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerMinimalBottomBar(
    uiState: PlayerUiState,
    scene: SceneItem,
    accent: Color,
    primaryFocusRequester: FocusRequester,
    slideshowFocusRequester: FocusRequester,
    audioMixerButtonRequester: FocusRequester,
    scenesButtonRequester: FocusRequester,
    settingsButtonRequester: FocusRequester,
    onInteraction: () -> Unit,
    onPreviousScene: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextScene: () -> Unit,
    onToggleSlideshow: () -> Unit,
    onOpenAudioMixer: () -> Unit,
    onOpenFilmstrip: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClose: () -> Unit
) {
    val barShape = RoundedCornerShape(22.dp)
    val glassBorderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.24f),
            accent.copy(alpha = 0.16f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.35f to Color(0x9907090E),
                    1.0f to Color(0xE807090E)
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
                .clip(barShape)
                .background(AmbienceColors.GlassBar)
                .background(
                    Brush.horizontalGradient(
                        0.0f to accent.copy(alpha = 0.10f),
                        0.55f to Color.Transparent,
                        1.0f to Color.Transparent
                    )
                )
                .border(1.dp, glassBorderBrush, barShape)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Row 1: Editorial Scene Info + Compact Status Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = uiState.currentCategoryTitle.uppercase(),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = scene.title,
                        color = AmbienceColors.OnSurface,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (scene.visualType == VisualType.IMAGE && uiState.categoryImageCount > 0) {
                        StatusChip(
                            icon = Icons.Rounded.AutoAwesomeMotion,
                            text = stringResource(
                                R.string.player_image_counter_fmt,
                                uiState.categoryImageIndex,
                                uiState.categoryImageCount
                            ),
                            accent = accent,
                            highlighted = uiState.slideshowPlaying
                        )
                    }

                    StatusChip(
                        icon = audioModeIcon(uiState.audioMode),
                        text = audioModeShortLabel(uiState.audioMode),
                        accent = accent,
                        highlighted = uiState.audioMode != AudioMode.SILENT
                    )

                    if (uiState.sleepRemainingSeconds != null) {
                        val mins = (uiState.sleepRemainingSeconds + 59) / 60
                        StatusChip(
                            icon = Icons.Rounded.Bedtime,
                            text = stringResource(R.string.sleep_remaining_min_fmt, mins),
                            accent = accent,
                            highlighted = true
                        )
                    }
                }
            }

            // Thin slideshow progress strip
            if (scene.visualType == VisualType.IMAGE && uiState.categoryImageCount > 1) {
                val targetProgress = (uiState.categoryImageIndex.toFloat() /
                    uiState.categoryImageCount.toFloat()).coerceIn(0f, 1f)
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = tween(durationMillis = 360),
                    label = "slide_progress"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent)
                    )
                }
            }

            // Row 2: Spacious Single-Row Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Transport controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OsdCircleIconButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.player_prev_scene),
                        accent = accent,
                        size = 44.dp,
                        iconSize = 22.dp,
                        onClick = onPreviousScene
                    )
                    OsdCircleIconButton(
                        icon = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.player_play_pause),
                        accent = accent,
                        size = 48.dp,
                        iconSize = 26.dp,
                        highlighted = true,
                        modifier = Modifier.focusRequester(primaryFocusRequester),
                        onClick = onTogglePlayPause
                    )
                    OsdCircleIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.player_next_scene),
                        accent = accent,
                        size = 44.dp,
                        iconSize = 22.dp,
                        onClick = onNextScene
                    )
                }

                // Primary Layer-2 Triggers
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.categoryImageCount > 1) {
                        OsdActionPill(
                            icon = if (uiState.slideshowPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            label = if (uiState.slideshowPlaying) {
                                stringResource(R.string.slideshow_playing)
                            } else {
                                stringResource(R.string.slideshow_play_action)
                            },
                            selected = uiState.slideshowPlaying,
                            accent = accent,
                            modifier = Modifier.focusRequester(slideshowFocusRequester),
                            onClick = onToggleSlideshow
                        )
                    }

                    OsdActionPill(
                        icon = Icons.Rounded.GraphicEq,
                        label = stringResource(R.string.player_audio_mixer),
                        selected = false,
                        accent = accent,
                        modifier = Modifier.focusRequester(audioMixerButtonRequester),
                        onClick = onOpenAudioMixer
                    )

                    OsdActionPill(
                        icon = Icons.Rounded.PhotoLibrary,
                        label = stringResource(R.string.player_scenes),
                        selected = false,
                        accent = accent,
                        modifier = Modifier.focusRequester(scenesButtonRequester),
                        onClick = onOpenFilmstrip
                    )

                    OsdActionPill(
                        icon = Icons.Rounded.Settings,
                        label = stringResource(R.string.player_settings),
                        selected = false,
                        accent = accent,
                        modifier = Modifier.focusRequester(settingsButtonRequester),
                        onClick = onOpenSettings
                    )
                }

                // Right Utilities: Favorite + Home
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OsdCircleIconButton(
                        icon = if (uiState.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (uiState.isFavorite) {
                            stringResource(R.string.player_favorite_remove)
                        } else {
                            stringResource(R.string.player_favorite_add)
                        },
                        accent = accent,
                        size = 44.dp,
                        iconSize = 21.dp,
                        highlighted = uiState.isFavorite,
                        onClick = onToggleFavorite
                    )

                    OsdCircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_to_home),
                        accent = accent,
                        size = 44.dp,
                        iconSize = 21.dp,
                        onClick = onClose
                    )
                }
            }

            // Row 3: Subtle Remote Guidance
            Text(
                text = stringResource(R.string.player_osd_compact_hint),
                color = AmbienceColors.MutedText,
                fontSize = 12.sp
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerAudioMixerDrawer(
    uiState: PlayerUiState,
    scene: SceneItem,
    accent: Color,
    initialFocusRequester: FocusRequester,
    onInteraction: () -> Unit,
    onSelectAudioMode: (AudioMode) -> Unit,
    onAdjustAmbienceVolume: (Float) -> Unit,
    onAdjustMusicVolume: (Float) -> Unit,
    onSelectMusicTrack: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val drawerShape = RoundedCornerShape(24.dp)
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .width(540.dp)
            .heightIn(max = 476.dp)
            .clip(drawerShape)
            .background(AmbienceColors.GlassDrawer)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.24f), accent.copy(alpha = 0.18f))
                ),
                shape = drawerShape
            )
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    onInteraction()
                }
                false
            }
            .verticalScroll(scrollState)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.drawer_audio_title),
                    color = AmbienceColors.OnSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = scene.title,
                    color = AmbienceColors.SecondaryText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.modal_back_close_hint),
                color = AmbienceColors.SecondaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmbienceColors.GlassChip)
                    .border(1.dp, AmbienceColors.GlassBorderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Section 1: 2x2 Audio Mode Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DrawerSectionHeader(title = stringResource(R.string.drawer_audio_mode_section))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MixerModeButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeOff,
                    label = stringResource(R.string.audio_mode_silent),
                    selected = uiState.audioMode == AudioMode.SILENT,
                    enabled = true,
                    accent = accent,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(initialFocusRequester),
                    onClick = { onSelectAudioMode(AudioMode.SILENT) }
                )
                MixerModeButton(
                    icon = Icons.Rounded.GraphicEq,
                    label = stringResource(R.string.audio_mode_ambience),
                    selected = uiState.audioMode == AudioMode.AMBIENCE_ONLY,
                    enabled = scene.hasAmbienceAudio,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectAudioMode(AudioMode.AMBIENCE_ONLY) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MixerModeButton(
                    icon = Icons.Rounded.MusicNote,
                    label = stringResource(R.string.audio_mode_music),
                    selected = uiState.audioMode == AudioMode.MUSIC_ONLY,
                    enabled = scene.hasMusic,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectAudioMode(AudioMode.MUSIC_ONLY) }
                )
                MixerModeButton(
                    icon = Icons.Rounded.LibraryMusic,
                    label = stringResource(R.string.audio_mode_both),
                    selected = uiState.audioMode == AudioMode.BOTH,
                    enabled = scene.hasAmbienceAudio && scene.hasMusic,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectAudioMode(AudioMode.BOTH) }
                )
            }
        }

        // Section 2: Stacked Vertical Sliders (No horizontal neighbors -> zero D-pad trap)
        if (scene.hasAmbienceAudio || scene.hasMusic) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerSectionHeader(title = stringResource(R.string.drawer_volume_section))
                    Text(
                        text = stringResource(R.string.drawer_volume_hint),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (scene.hasAmbienceAudio) {
                    TvDrawerVolumeSlider(
                        icon = Icons.Rounded.GraphicEq,
                        label = scene.ambienceLabel.ifBlank {
                            stringResource(R.string.volume_ambience_default)
                        },
                        volume = uiState.ambienceVolume,
                        active = uiState.ambienceActive,
                        accent = accent,
                        onStep = onAdjustAmbienceVolume
                    )
                }

                if (scene.hasMusic) {
                    TvDrawerVolumeSlider(
                        icon = Icons.Rounded.Audiotrack,
                        label = stringResource(R.string.volume_music_prefix),
                        volume = uiState.musicVolume,
                        active = uiState.musicActive,
                        accent = accent,
                        onStep = onAdjustMusicVolume
                    )
                }
            }
        }

        // Section 3: Direct Music Track Selector
        if (scene.hasMusic) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DrawerSectionHeader(title = stringResource(R.string.drawer_tracks_section))
                scene.musicTracks.forEachIndexed { index, track ->
                    val isSelected = index == uiState.selectedMusicIndex && uiState.musicActive
                    TrackSelectRow(
                        track = track,
                        selected = isSelected,
                        accent = accent,
                        onClick = { onSelectMusicTrack(index) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerSettingsDrawer(
    uiState: PlayerUiState,
    scene: SceneItem,
    selectedLanguageTag: String,
    accent: Color,
    initialFocusRequester: FocusRequester,
    onInteraction: () -> Unit,
    onCycleSlideshowInterval: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onCycleClockMode: () -> Unit,
    onCycleDimmerLevel: () -> Unit,
    onStepLanguage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val drawerShape = RoundedCornerShape(24.dp)
    val scrollState = rememberScrollState()
    val hasSlideshow = uiState.categoryImageCount > 1

    Column(
        modifier = modifier
            .width(520.dp)
            .heightIn(max = 460.dp)
            .clip(drawerShape)
            .background(AmbienceColors.GlassDrawer)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.24f), accent.copy(alpha = 0.18f))
                ),
                shape = drawerShape
            )
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    onInteraction()
                }
                false
            }
            .verticalScroll(scrollState)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.drawer_settings_title),
                    color = AmbienceColors.OnSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = scene.title,
                    color = AmbienceColors.SecondaryText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.modal_back_close_hint),
                color = AmbienceColors.SecondaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmbienceColors.GlassChip)
                    .border(1.dp, AmbienceColors.GlassBorderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        if (hasSlideshow) {
            TvSettingRow(
                icon = Icons.Rounded.AvTimer,
                title = stringResource(R.string.setting_slideshow_interval),
                value = stringResource(R.string.slideshow_interval_fmt, uiState.slideshowIntervalSeconds),
                active = uiState.slideshowPlaying,
                accent = accent,
                modifier = Modifier.focusRequester(initialFocusRequester),
                onClick = onCycleSlideshowInterval
            )
        }

        val sleepValue = if (uiState.sleepTimerMinutes == null) {
            stringResource(R.string.sleep_timer_off)
        } else {
            val minsLeft = ((uiState.sleepRemainingSeconds ?: (uiState.sleepTimerMinutes * 60)) + 59) / 60
            stringResource(R.string.sleep_timer_minutes, minsLeft)
        }
        TvSettingRow(
            icon = Icons.Rounded.Bedtime,
            title = stringResource(R.string.setting_sleep_timer),
            value = sleepValue,
            active = uiState.sleepTimerMinutes != null,
            accent = accent,
            modifier = if (!hasSlideshow) Modifier.focusRequester(initialFocusRequester) else Modifier,
            onClick = onCycleSleepTimer
        )

        val clockValue = if (!uiState.showClock) {
            stringResource(R.string.clock_style_off)
        } else {
            when (uiState.clockStyle) {
                ClockStyle.CORNER_MINIMAL -> stringResource(R.string.clock_style_minimal)
                ClockStyle.CORNER_DATE -> stringResource(R.string.clock_style_date)
                ClockStyle.AMBIENT_LARGE -> stringResource(R.string.clock_style_large)
            }
        }
        TvSettingRow(
            icon = Icons.Rounded.AccessTime,
            title = stringResource(R.string.setting_clock_style),
            value = clockValue,
            active = uiState.showClock,
            accent = accent,
            onClick = onCycleClockMode
        )

        val dimmerPercent = (uiState.dimmerLevel * 100f).roundToInt()
        val dimmerValue = if (dimmerPercent <= 0) {
            stringResource(R.string.dimmer_off)
        } else {
            stringResource(R.string.dimmer_percent_fmt, dimmerPercent)
        }
        TvSettingRow(
            icon = Icons.Rounded.Brightness4,
            title = stringResource(R.string.setting_night_dimmer),
            value = dimmerValue,
            active = dimmerPercent > 0,
            accent = accent,
            onClick = onCycleDimmerLevel
        )

        TvLanguageSettingRow(
            selectedLanguageTag = selectedLanguageTag,
            accent = accent,
            onStepLanguage = onStepLanguage
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlayerSceneFilmstrip(
    uiState: PlayerUiState,
    accent: Color,
    selectedFocusRequester: FocusRequester,
    onInteraction: () -> Unit,
    onSelectScene: (SceneItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val scenes = uiState.currentCategoryScenes
    if (scenes.isEmpty()) return

    val currentId = uiState.currentScene?.id
    val selectedIndex = remember(scenes, currentId) {
        scenes.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val pivotSpec = remember { TvPivotBringIntoViewSpec(parentFraction = 0.08f) }

    LaunchedEffect(selectedIndex) {
        listState.scrollToItem(selectedIndex)
    }

    val panelShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.32f to Color(0xAA07090E),
                    1.0f to Color(0xF007090E)
                )
            )
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    onInteraction()
                }
                false
            }
            .padding(horizontal = 36.dp, vertical = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(panelShape)
                .background(AmbienceColors.GlassBar)
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.24f), accent.copy(alpha = 0.16f))
                    ),
                    panelShape
                )
                .padding(top = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.filmstrip_title_fmt, uiState.currentCategoryTitle),
                    color = AmbienceColors.OnSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.filmstrip_hint),
                    color = AmbienceColors.SecondaryText,
                    fontSize = 12.sp
                )
            }

            CompositionLocalProvider(LocalBringIntoViewSpec provides pivotSpec) {
                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(
                        items = scenes,
                        key = { _, item -> item.id }
                    ) { _, item ->
                        val isCurrent = item.id == currentId
                        val itemAccent = parseHexColor(item.accentHex, accent)
                        FilmstripSceneCard(
                            scene = item,
                            isCurrent = isCurrent,
                            accent = itemAccent,
                            modifier = if (isCurrent) {
                                Modifier.focusRequester(selectedFocusRequester)
                            } else {
                                Modifier
                            },
                            onClick = { onSelectScene(item) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FilmstripSceneCard(
    scene: SceneItem,
    isCurrent: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val focusedInk = contrastingOnAccent(accent)

    Card(
        onClick = onClick,
        modifier = modifier
            .width(194.dp)
            .height(108.dp)
            .onFocusChanged { isFocused = it.isFocused },
        shape = CardDefaults.shape(shape = shape),
        scale = CardDefaults.scale(focusedScale = 1.07f),
        glow = CardDefaults.glow(
            focusedGlow = Glow(
                elevationColor = accent.copy(alpha = 0.50f),
                elevation = 16.dp
            )
        ),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = if (isCurrent) 2.dp else 1.dp,
                    color = if (isCurrent) accent.copy(alpha = 0.85f) else Color(0x22FFFFFF)
                ),
                shape = shape
            ),
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, accent),
                shape = shape
            )
        ),
        colors = CardDefaults.colors(
            containerColor = AmbienceColors.Surface,
            focusedContainerColor = AmbienceColors.SurfaceVariant
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = scene.thumbnailUri,
                contentDescription = scene.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color(0x2807090E),
                            1.0f to Color(0xEA07090E)
                        )
                    )
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.player_now_playing),
                        color = focusedInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = scene.title,
                color = AmbienceColors.OnSurface,
                fontSize = 13.sp,
                fontWeight = if (isFocused || isCurrent) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun OsdCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    accent: Color,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val focusedInk = contrastingOnAccent(accent)
    IconButton(
        onClick = onClick,
        modifier = modifier.size(size),
        shape = IconButtonDefaults.shape(shape = CircleShape),
        scale = IconButtonDefaults.scale(focusedScale = 1.10f),
        colors = IconButtonDefaults.colors(
            containerColor = if (highlighted) accent.copy(alpha = 0.22f) else AmbienceColors.GlassChip,
            contentColor = if (highlighted) accent else AmbienceColors.OnSurface,
            focusedContainerColor = accent,
            focusedContentColor = focusedInk
        ),
        border = IconButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (highlighted) accent.copy(alpha = 0.65f) else AmbienceColors.GlassBorderSubtle
                ),
                shape = CircleShape
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                shape = CircleShape
            )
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
private fun OsdActionPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val focusedInk = contrastingOnAccent(accent)
    Button(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = ButtonDefaults.scale(focusedScale = 1.06f),
        colors = ButtonDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.24f) else AmbienceColors.GlassChip,
            contentColor = if (selected) accent else AmbienceColors.OnSurface,
            focusedContainerColor = accent,
            focusedContentColor = focusedInk
        ),
        border = ButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) accent.copy(alpha = 0.80f) else AmbienceColors.GlassBorderSubtle
                ),
                shape = RoundedCornerShape(12.dp)
            ),
            focusedBorder = Border(
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(12.dp)
            )
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StatusChip(
    icon: ImageVector,
    text: String,
    accent: Color,
    highlighted: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (highlighted) accent.copy(alpha = 0.18f) else AmbienceColors.GlassChip)
            .border(
                width = 1.dp,
                color = if (highlighted) accent.copy(alpha = 0.55f) else AmbienceColors.GlassBorderSubtle,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) accent else AmbienceColors.SecondaryText,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            color = if (highlighted) AmbienceColors.OnSurface else AmbienceColors.SecondaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun MixerModeButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val focusedInk = contrastingOnAccent(accent)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = ButtonDefaults.scale(focusedScale = 1.04f),
        colors = ButtonDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.25f) else AmbienceColors.GlassChip,
            contentColor = if (selected) accent else AmbienceColors.OnSurface,
            focusedContainerColor = accent,
            focusedContentColor = focusedInk,
            disabledContainerColor = Color(0x441B2334),
            disabledContentColor = Color(0x66A8B1C2)
        ),
        border = ButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) accent else AmbienceColors.GlassBorderSubtle
                ),
                shape = RoundedCornerShape(12.dp)
            )
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvDrawerVolumeSlider(
    icon: ImageVector,
    label: String,
    volume: Float,
    active: Boolean,
    accent: Color,
    onStep: (Float) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val clamped = volume.coerceIn(0f, 1f)
    val percent = (clamped * 100f).roundToInt()
    val animatedFill by animateFloatAsState(
        targetValue = if (active) clamped else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "drawer_vol_fill"
    )
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isFocused) AmbienceColors.SurfaceVariant else AmbienceColors.GlassChip)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) accent else AmbienceColors.GlassBorderSubtle,
                shape = shape
            )
            .onFocusChanged { isFocused = it.isFocused }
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
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) accent else AmbienceColors.SecondaryText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    color = AmbienceColors.OnSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (active) {
                    stringResource(R.string.drawer_volume_percent_fmt, percent)
                } else {
                    stringResource(R.string.drawer_volume_off)
                },
                color = if (isFocused) accent else AmbienceColors.SecondaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isFocused) accent else accent.copy(alpha = 0.85f))
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TrackSelectRow(
    track: MusicTrack,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val focusedInk = contrastingOnAccent(accent)
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = ButtonDefaults.scale(focusedScale = 1.03f),
        colors = ButtonDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.22f) else AmbienceColors.GlassChip,
            contentColor = if (selected) AmbienceColors.OnSurface else AmbienceColors.SecondaryText,
            focusedContainerColor = accent,
            focusedContentColor = focusedInk
        ),
        border = ButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) accent.copy(alpha = 0.8f) else AmbienceColors.GlassBorderSubtle
                ),
                shape = RoundedCornerShape(12.dp)
            )
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = track.title,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvSettingRow(
    icon: ImageVector,
    title: String,
    value: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val focusedInk = contrastingOnAccent(accent)
    var isFocused by remember { mutableStateOf(false) }

    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(14.dp)),
        scale = ButtonDefaults.scale(focusedScale = 1.03f),
        colors = ButtonDefaults.colors(
            containerColor = if (active) accent.copy(alpha = 0.16f) else AmbienceColors.GlassChip,
            contentColor = AmbienceColors.OnSurface,
            focusedContainerColor = accent,
            focusedContentColor = focusedInk
        ),
        border = ButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (active) accent.copy(alpha = 0.55f) else AmbienceColors.GlassBorderSubtle
                ),
                shape = RoundedCornerShape(14.dp)
            )
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isFocused) focusedInk else if (active) accent else AmbienceColors.SecondaryText,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                color = if (isFocused) focusedInk else if (active) accent else AmbienceColors.SecondaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvLanguageSettingRow(
    selectedLanguageTag: String,
    accent: Color,
    onStepLanguage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedLang = AppLanguage.fromTag(selectedLanguageTag)
    val displayValue = if (selectedLang == AppLanguage.SYSTEM) {
        stringResource(R.string.language_system_auto)
    } else {
        selectedLang.nativeName
    }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focusedInk = contrastingOnAccent(accent)
    var isFocused by remember { mutableStateOf(false) }

    Button(
        onClick = { onStepLanguage(1) },
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.nativeKeyEvent.keyCode) {
                        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                            onStepLanguage(if (isRtl) 1 else -1)
                            true
                        }

                        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                            onStepLanguage(if (isRtl) -1 else 1)
                            true
                        }

                        else -> false
                    }
                } else {
                    false
                }
            },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(14.dp)),
        scale = ButtonDefaults.scale(focusedScale = 1.03f),
        colors = ButtonDefaults.colors(
            containerColor = if (selectedLang != AppLanguage.SYSTEM) accent.copy(alpha = 0.16f) else AmbienceColors.GlassChip,
            contentColor = AmbienceColors.OnSurface,
            focusedContainerColor = accent,
            focusedContentColor = focusedInk
        ),
        border = ButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selectedLang != AppLanguage.SYSTEM) accent.copy(alpha = 0.55f) else AmbienceColors.GlassBorderSubtle
                ),
                shape = RoundedCornerShape(14.dp)
            )
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = if (isFocused) focusedInk else accent,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = stringResource(R.string.setting_language),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "◀ $displayValue ▶",
                color = if (isFocused) focusedInk else accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun DrawerSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = AmbienceColors.SecondaryText,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp
    )
}

private fun audioModeIcon(mode: AudioMode): ImageVector = when (mode) {
    AudioMode.SILENT -> Icons.AutoMirrored.Rounded.VolumeOff
    AudioMode.AMBIENCE_ONLY -> Icons.Rounded.GraphicEq
    AudioMode.MUSIC_ONLY -> Icons.Rounded.MusicNote
    AudioMode.BOTH -> Icons.Rounded.LibraryMusic
}

@Composable
private fun audioModeShortLabel(mode: AudioMode): String = when (mode) {
    AudioMode.SILENT -> stringResource(R.string.audio_mode_silent)
    AudioMode.AMBIENCE_ONLY -> stringResource(R.string.audio_mode_ambience)
    AudioMode.MUSIC_ONLY -> stringResource(R.string.audio_mode_music)
    AudioMode.BOTH -> stringResource(R.string.audio_mode_both)
}
