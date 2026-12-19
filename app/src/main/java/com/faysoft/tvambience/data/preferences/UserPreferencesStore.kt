package com.faysoft.tvambience.data.preferences

import android.content.Context
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.player.AudioMixCalculator
import com.faysoft.tvambience.ui.player.AtmosphericEffectMode
import kotlin.math.abs

enum class ClockStyle {
    CORNER_MINIMAL,
    CORNER_DATE,
    AMBIENT_LARGE
}

data class UserPreferencesState(
    val favoriteSceneIds: List<String> = emptyList(),
    val recentSceneIds: List<String> = emptyList(),
    val showClock: Boolean = false,
    val clockStyle: ClockStyle = ClockStyle.CORNER_MINIMAL,
    val slideshowIntervalSeconds: Int = 15,
    val dimmerLevel: Float = 0f,
    val preferredAudioMode: AudioMode = AudioMode.BOTH,
    val preferredAmbienceVolume: Float = 0.70f,
    val preferredMusicVolume: Float = 0.55f,
    val hasCustomAudioPrefs: Boolean = false,
    val languageTag: String = "",
    val donationCount: Int = 0,
    val lastDonationPromptEpochMs: Long = 0L,
    val atmosphericEffectMode: AtmosphericEffectMode = AtmosphericEffectMode.AUTO
)

object PreferenceListHelper {

    private val dimmerSteps = listOf(0f, 0.25f, 0.45f, 0.65f)

    fun toggleFavorite(
        current: List<String>,
        sceneId: String,
        maxSize: Int = 24
    ): List<String> {
        val trimmed = sceneId.trim()
        if (trimmed.isEmpty()) return current
        return if (trimmed in current) {
            current.filterNot { it == trimmed }
        } else {
            (listOf(trimmed) + current).distinct().take(maxSize)
        }
    }

    fun recordRecent(
        current: List<String>,
        sceneId: String,
        maxSize: Int = 12
    ): List<String> {
        val trimmed = sceneId.trim()
        if (trimmed.isEmpty()) return current
        return (listOf(trimmed) + current.filterNot { it == trimmed })
            .distinct()
            .take(maxSize)
    }

    fun encodeIds(ids: List<String>): String =
        ids.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")

    fun decodeIds(raw: String?): List<String> =
        raw.orEmpty()
            .split(",")
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()

    fun nextDimmerLevel(current: Float): Float {
        val idx = dimmerSteps.indexOfFirst { abs(it - current) <= 0.02f }
        return if (idx < 0) {
            dimmerSteps[1]
        } else {
            dimmerSteps[(idx + 1) % dimmerSteps.size]
        }
    }

    fun nextClockMode(showClock: Boolean, currentStyle: ClockStyle): Pair<Boolean, ClockStyle> {
        if (!showClock) {
            return true to ClockStyle.CORNER_MINIMAL
        }
        return when (currentStyle) {
            ClockStyle.CORNER_MINIMAL -> true to ClockStyle.CORNER_DATE
            ClockStyle.CORNER_DATE -> true to ClockStyle.AMBIENT_LARGE
            ClockStyle.AMBIENT_LARGE -> false to ClockStyle.CORNER_MINIMAL
        }
    }

    fun nextSlideshowInterval(current: Int): Int = when (current) {
        10 -> 15
        15 -> 30
        30 -> 60
        else -> 10
    }

    fun applyDefaultAudioMode(prefs: UserPreferencesState, mode: AudioMode): UserPreferencesState {
        val nextAmbienceVol = if (mode == AudioMode.AMBIENCE_ONLY || mode == AudioMode.BOTH) {
            prefs.preferredAmbienceVolume.coerceAtLeast(0.2f)
        } else {
            prefs.preferredAmbienceVolume
        }
        val nextMusicVol = if (mode == AudioMode.MUSIC_ONLY || mode == AudioMode.BOTH) {
            prefs.preferredMusicVolume.coerceAtLeast(0.2f)
        } else {
            prefs.preferredMusicVolume
        }
        return prefs.copy(
            preferredAudioMode = mode,
            preferredAmbienceVolume = nextAmbienceVol,
            preferredMusicVolume = nextMusicVol,
            hasCustomAudioPrefs = true
        )
    }

    fun adjustDefaultAmbienceVolume(prefs: UserPreferencesState, delta: Float): UserPreferencesState {
        val newVol = AudioMixCalculator.stepVolume(prefs.preferredAmbienceVolume, delta)
        val nextMode = when {
            newVol <= 0f && prefs.preferredAudioMode == AudioMode.BOTH -> AudioMode.MUSIC_ONLY
            newVol <= 0f && prefs.preferredAudioMode == AudioMode.AMBIENCE_ONLY -> AudioMode.SILENT
            newVol > 0f && prefs.preferredAudioMode == AudioMode.SILENT -> AudioMode.AMBIENCE_ONLY
            newVol > 0f && prefs.preferredAudioMode == AudioMode.MUSIC_ONLY -> AudioMode.BOTH
            else -> prefs.preferredAudioMode
        }
        return prefs.copy(
            preferredAudioMode = nextMode,
            preferredAmbienceVolume = newVol,
            hasCustomAudioPrefs = true
        )
    }

    fun adjustDefaultMusicVolume(prefs: UserPreferencesState, delta: Float): UserPreferencesState {
        val newVol = AudioMixCalculator.stepVolume(prefs.preferredMusicVolume, delta)
        val nextMode = when {
            newVol <= 0f && prefs.preferredAudioMode == AudioMode.BOTH -> AudioMode.AMBIENCE_ONLY
            newVol <= 0f && prefs.preferredAudioMode == AudioMode.MUSIC_ONLY -> AudioMode.SILENT
            newVol > 0f && prefs.preferredAudioMode == AudioMode.SILENT -> AudioMode.MUSIC_ONLY
            newVol > 0f && prefs.preferredAudioMode == AudioMode.AMBIENCE_ONLY -> AudioMode.BOTH
            else -> prefs.preferredAudioMode
        }
        return prefs.copy(
            preferredAudioMode = nextMode,
            preferredMusicVolume = newVol,
            hasCustomAudioPrefs = true
        )
    }
}

interface UserPreferencesStore {
    fun load(): UserPreferencesState
    fun save(state: UserPreferencesState)
}

class SharedPreferencesUserStore(context: Context) : UserPreferencesStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun load(): UserPreferencesState {
        val clockStyleName = prefs.getString(KEY_CLOCK_STYLE, ClockStyle.CORNER_MINIMAL.name)
        val clockStyle = runCatching {
            ClockStyle.valueOf(clockStyleName ?: ClockStyle.CORNER_MINIMAL.name)
        }.getOrDefault(ClockStyle.CORNER_MINIMAL)

        val interval = prefs.getInt(KEY_SLIDESHOW_INTERVAL, 15)
            .takeIf { it in VALID_INTERVALS } ?: 15

        val dimmer = prefs.getFloat(KEY_DIMMER_LEVEL, 0f).coerceIn(0f, 0.7f)

        val audioModeName = prefs.getString(KEY_PREFERRED_AUDIO_MODE, AudioMode.BOTH.name)
        val preferredAudioMode = runCatching {
            AudioMode.valueOf(audioModeName ?: AudioMode.BOTH.name)
        }.getOrDefault(AudioMode.BOTH)

        val preferredAmbienceVolume = prefs.getFloat(KEY_PREFERRED_AMBIENCE_VOLUME, 0.70f).coerceIn(0f, 1f)
        val preferredMusicVolume = prefs.getFloat(KEY_PREFERRED_MUSIC_VOLUME, 0.55f).coerceIn(0f, 1f)
        val hasCustomAudioPrefs = prefs.getBoolean(KEY_HAS_CUSTOM_AUDIO_PREFS, false)
        val languageTag = prefs.getString(KEY_LANGUAGE_TAG, "").orEmpty()
        val donationCount = prefs.getInt(KEY_DONATION_COUNT, 0).coerceAtLeast(0)
        val lastDonationPromptEpochMs = prefs.getLong(KEY_LAST_DONATION_PROMPT_MS, 0L).coerceAtLeast(0L)
        val effectModeName = prefs.getString(KEY_ATMOSPHERIC_EFFECT, AtmosphericEffectMode.AUTO.name)
        val atmosphericEffectMode = runCatching {
            AtmosphericEffectMode.valueOf(effectModeName ?: AtmosphericEffectMode.AUTO.name)
        }.getOrDefault(AtmosphericEffectMode.AUTO)

        return UserPreferencesState(
            favoriteSceneIds = PreferenceListHelper.decodeIds(prefs.getString(KEY_FAVORITES, "")),
            recentSceneIds = PreferenceListHelper.decodeIds(prefs.getString(KEY_RECENTS, "")),
            showClock = prefs.getBoolean(KEY_SHOW_CLOCK, false),
            clockStyle = clockStyle,
            slideshowIntervalSeconds = interval,
            dimmerLevel = dimmer,
            preferredAudioMode = preferredAudioMode,
            preferredAmbienceVolume = preferredAmbienceVolume,
            preferredMusicVolume = preferredMusicVolume,
            hasCustomAudioPrefs = hasCustomAudioPrefs,
            languageTag = languageTag,
            donationCount = donationCount,
            lastDonationPromptEpochMs = lastDonationPromptEpochMs,
            atmosphericEffectMode = atmosphericEffectMode
        )
    }

    override fun save(state: UserPreferencesState) {
        prefs.edit()
            .putString(KEY_FAVORITES, PreferenceListHelper.encodeIds(state.favoriteSceneIds))
            .putString(KEY_RECENTS, PreferenceListHelper.encodeIds(state.recentSceneIds))
            .putBoolean(KEY_SHOW_CLOCK, state.showClock)
            .putString(KEY_CLOCK_STYLE, state.clockStyle.name)
            .putInt(KEY_SLIDESHOW_INTERVAL, state.slideshowIntervalSeconds)
            .putFloat(KEY_DIMMER_LEVEL, state.dimmerLevel.coerceIn(0f, 0.7f))
            .putString(KEY_PREFERRED_AUDIO_MODE, state.preferredAudioMode.name)
            .putFloat(KEY_PREFERRED_AMBIENCE_VOLUME, state.preferredAmbienceVolume.coerceIn(0f, 1f))
            .putFloat(KEY_PREFERRED_MUSIC_VOLUME, state.preferredMusicVolume.coerceIn(0f, 1f))
            .putBoolean(KEY_HAS_CUSTOM_AUDIO_PREFS, state.hasCustomAudioPrefs)
            .putString(KEY_LANGUAGE_TAG, state.languageTag)
            .putInt(KEY_DONATION_COUNT, state.donationCount.coerceAtLeast(0))
            .putLong(KEY_LAST_DONATION_PROMPT_MS, state.lastDonationPromptEpochMs.coerceAtLeast(0L))
            .putString(KEY_ATMOSPHERIC_EFFECT, state.atmosphericEffectMode.name)
            .apply()
    }

    internal companion object {
        const val PREFS_NAME = "tv_ambience_user_prefs"
        const val KEY_FAVORITES = "favorite_scene_ids"
        const val KEY_RECENTS = "recent_scene_ids"
        const val KEY_SHOW_CLOCK = "show_clock"
        const val KEY_CLOCK_STYLE = "clock_style"
        const val KEY_SLIDESHOW_INTERVAL = "slideshow_interval_seconds"
        const val KEY_DIMMER_LEVEL = "dimmer_level"
        const val KEY_PREFERRED_AUDIO_MODE = "preferred_audio_mode"
        const val KEY_PREFERRED_AMBIENCE_VOLUME = "preferred_ambience_volume"
        const val KEY_PREFERRED_MUSIC_VOLUME = "preferred_music_volume"
        const val KEY_HAS_CUSTOM_AUDIO_PREFS = "has_custom_audio_prefs"
        const val KEY_LANGUAGE_TAG = "language_tag"
        const val KEY_DONATION_COUNT = "donation_count"
        const val KEY_LAST_DONATION_PROMPT_MS = "last_donation_prompt_ms"
        const val KEY_ATMOSPHERIC_EFFECT = "atmospheric_effect_mode"
        val VALID_INTERVALS = setOf(10, 15, 30, 60)
    }
}
