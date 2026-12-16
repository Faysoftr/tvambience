package com.faysoft.tvambience.data.preferences

import android.content.Context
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
    val dimmerLevel: Float = 0f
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

        return UserPreferencesState(
            favoriteSceneIds = PreferenceListHelper.decodeIds(prefs.getString(KEY_FAVORITES, "")),
            recentSceneIds = PreferenceListHelper.decodeIds(prefs.getString(KEY_RECENTS, "")),
            showClock = prefs.getBoolean(KEY_SHOW_CLOCK, false),
            clockStyle = clockStyle,
            slideshowIntervalSeconds = interval,
            dimmerLevel = dimmer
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
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "tv_ambience_user_prefs"
        const val KEY_FAVORITES = "favorite_scene_ids"
        const val KEY_RECENTS = "recent_scene_ids"
        const val KEY_SHOW_CLOCK = "show_clock"
        const val KEY_CLOCK_STYLE = "clock_style"
        const val KEY_SLIDESHOW_INTERVAL = "slideshow_interval_seconds"
        const val KEY_DIMMER_LEVEL = "dimmer_level"
        val VALID_INTERVALS = setOf(10, 15, 30, 60)
    }
}
