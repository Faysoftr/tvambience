package com.faysoft.tvambience.player

import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.MusicTrack
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.preferences.ClockStyle
import com.faysoft.tvambience.data.repository.RadioStation
import com.faysoft.tvambience.ui.player.AtmosphericEffectMode

data class PlayerUiState(
    val currentScene: SceneItem? = null,
    val currentCategoryTitle: String = "",
    val currentCategoryIconKey: String = "",
    val currentCategoryScenes: List<SceneItem> = emptyList(),
    val nextPreloadImageUri: String? = null,
    val isPlaying: Boolean = true,
    val isFavorite: Boolean = false,
    val audioMode: AudioMode = AudioMode.SILENT,
    val ambienceVolume: Float = 0.75f,
    val musicVolume: Float = 0.5f,
    val selectedMusicIndex: Int = 0,
    val sleepTimerMinutes: Int? = null,
    val sleepRemainingSeconds: Int? = null,
    val showClock: Boolean = false,
    val clockStyle: ClockStyle = ClockStyle.CORNER_MINIMAL,
    val dimmerLevel: Float = 0f,
    val atmosphericEffectMode: AtmosphericEffectMode = AtmosphericEffectMode.AUTO,
    val sceneToastText: String? = null,
    val slideshowPlaying: Boolean = false,
    val slideshowIntervalSeconds: Int = 15,
    val categoryImageIndex: Int = 0,
    val categoryImageCount: Int = 0,
    val categoryHasVideo: Boolean = false,
    val activeRadioStation: RadioStation? = null,
    val radioSearchQuery: String = "",
    val radioSearchResults: List<RadioStation> = emptyList(),
    val radioSearchLoading: Boolean = false,
    val radioSearchError: Boolean = false,
    val externalMusicDetected: Boolean = false
) {
    val activeMusicTrack: MusicTrack?
        get() = currentScene?.musicTracks?.getOrNull(selectedMusicIndex)

    val hasAnyMusicSource: Boolean
        get() = currentScene?.hasMusic == true || activeRadioStation != null

    val ambienceActive: Boolean
        get() = currentScene?.hasAmbienceAudio == true &&
            (audioMode == AudioMode.AMBIENCE_ONLY || audioMode == AudioMode.BOTH)

    val musicActive: Boolean
        get() = hasAnyMusicSource &&
            (audioMode == AudioMode.MUSIC_ONLY || audioMode == AudioMode.BOTH)
}
