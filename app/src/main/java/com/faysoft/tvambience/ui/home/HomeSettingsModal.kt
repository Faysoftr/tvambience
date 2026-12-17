package com.faysoft.tvambience.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.faysoft.tvambience.R
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.preferences.ClockStyle
import com.faysoft.tvambience.data.preferences.UserPreferencesState
import com.faysoft.tvambience.ui.components.requestFocusSafely
import com.faysoft.tvambience.ui.components.themeNeonGlassSurface
import com.faysoft.tvambience.ui.player.AtmosphericEffectMode
import com.faysoft.tvambience.ui.player.DrawerSectionHeader
import com.faysoft.tvambience.ui.player.MixerModeButton
import com.faysoft.tvambience.ui.player.TvDrawerVolumeSlider
import com.faysoft.tvambience.ui.player.TvLanguageSettingRow
import com.faysoft.tvambience.ui.player.TvSettingRow
import com.faysoft.tvambience.ui.player.atmosphericEffectModeLabel
import com.faysoft.tvambience.ui.theme.AmbienceColors
import kotlin.math.roundToInt

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeSettingsModal(
    userPrefs: UserPreferencesState,
    sleepTimerMinutes: Int?,
    accent: Color,
    onSelectAudioMode: (AudioMode) -> Unit,
    onAdjustAmbienceVolume: (Float) -> Unit,
    onAdjustMusicVolume: (Float) -> Unit,
    onCycleSlideshowInterval: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onCycleClockMode: () -> Unit,
    onCycleDimmerLevel: () -> Unit,
    onCycleAtmosphericEffect: () -> Unit,
    onStepLanguage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val initialFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        requestFocusSafely(initialFocusRequester)
    }

    val ambienceActive = userPrefs.preferredAudioMode == AudioMode.AMBIENCE_ONLY ||
        userPrefs.preferredAudioMode == AudioMode.BOTH
    val musicActive = userPrefs.preferredAudioMode == AudioMode.MUSIC_ONLY ||
        userPrefs.preferredAudioMode == AudioMode.BOTH

    Column(
        modifier = modifier
            .padding(18.dp)
            .width(696.dp)
            .heightIn(max = 492.dp)
            .themeNeonGlassSurface(
                accent = accent,
                cornerRadius = 24.dp,
                glowSpread = 16.dp,
                glowAlpha = 0.30f
            )
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.home_settings_title),
                        color = AmbienceColors.OnSurface,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_settings_subtitle),
                        color = AmbienceColors.SecondaryText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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

        // Section 1: Audio Mode
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DrawerSectionHeader(title = stringResource(R.string.drawer_audio_mode_section))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    Triple(AudioMode.SILENT, Icons.AutoMirrored.Rounded.VolumeOff, R.string.audio_mode_silent),
                    Triple(AudioMode.AMBIENCE_ONLY, Icons.Rounded.GraphicEq, R.string.audio_mode_ambience),
                    Triple(AudioMode.MUSIC_ONLY, Icons.Rounded.MusicNote, R.string.audio_mode_music),
                    Triple(AudioMode.BOTH, Icons.Rounded.LibraryMusic, R.string.audio_mode_both)
                )
                modes.forEach { (mode, icon, labelRes) ->
                    val isSelected = userPrefs.preferredAudioMode == mode
                    MixerModeButton(
                        icon = icon,
                        label = stringResource(labelRes),
                        selected = isSelected,
                        enabled = true,
                        accent = accent,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isSelected) {
                                    Modifier.focusRequester(initialFocusRequester)
                                } else {
                                    Modifier
                                }
                            ),
                        onClick = { onSelectAudioMode(mode) }
                    )
                }
            }
        }

        // Section 2: Stacked Volume Sliders (no horizontal neighbors -> zero D-pad trap)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            TvDrawerVolumeSlider(
                icon = Icons.Rounded.GraphicEq,
                label = stringResource(R.string.volume_ambience_default),
                volume = userPrefs.preferredAmbienceVolume,
                active = ambienceActive,
                accent = accent,
                onStep = onAdjustAmbienceVolume
            )

            TvDrawerVolumeSlider(
                icon = Icons.Rounded.Audiotrack,
                label = stringResource(R.string.volume_music_prefix),
                volume = userPrefs.preferredMusicVolume,
                active = musicActive,
                accent = accent,
                onStep = onAdjustMusicVolume
            )
        }

        // Section 3: Slideshow & Screen Settings (2x2 Grid)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DrawerSectionHeader(title = stringResource(R.string.home_settings_display_section))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvSettingRow(
                    icon = Icons.Rounded.AvTimer,
                    title = stringResource(R.string.setting_slideshow_interval),
                    value = stringResource(R.string.slideshow_interval_fmt, userPrefs.slideshowIntervalSeconds),
                    active = true,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = onCycleSlideshowInterval
                )

                val sleepValue = if (sleepTimerMinutes == null) {
                    stringResource(R.string.sleep_timer_off)
                } else {
                    stringResource(R.string.sleep_timer_minutes, sleepTimerMinutes)
                }
                TvSettingRow(
                    icon = Icons.Rounded.Bedtime,
                    title = stringResource(R.string.setting_sleep_timer),
                    value = sleepValue,
                    active = sleepTimerMinutes != null,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = onCycleSleepTimer
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val clockValue = if (!userPrefs.showClock) {
                    stringResource(R.string.clock_style_off)
                } else {
                    when (userPrefs.clockStyle) {
                        ClockStyle.CORNER_MINIMAL -> stringResource(R.string.clock_style_minimal)
                        ClockStyle.CORNER_DATE -> stringResource(R.string.clock_style_date)
                        ClockStyle.AMBIENT_LARGE -> stringResource(R.string.clock_style_large)
                    }
                }
                TvSettingRow(
                    icon = Icons.Rounded.AccessTime,
                    title = stringResource(R.string.setting_clock_style),
                    value = clockValue,
                    active = userPrefs.showClock,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = onCycleClockMode
                )

                val dimmerPercent = (userPrefs.dimmerLevel * 100f).roundToInt()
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
                    modifier = Modifier.weight(1f),
                    onClick = onCycleDimmerLevel
                )
            }

            TvSettingRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.setting_atmospheric_effect),
                value = atmosphericEffectModeLabel(userPrefs.atmosphericEffectMode),
                active = userPrefs.atmosphericEffectMode != AtmosphericEffectMode.OFF,
                accent = accent,
                onClick = onCycleAtmosphericEffect
            )

            TvLanguageSettingRow(
                selectedLanguageTag = userPrefs.languageTag,
                accent = accent,
                onStepLanguage = onStepLanguage
            )
        }
    }
}
