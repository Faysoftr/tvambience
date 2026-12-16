package com.faysoft.tvambience.data.model

enum class VisualType {
    VIDEO,
    IMAGE
}

enum class AudioMode {
    SILENT,
    AMBIENCE_ONLY,
    MUSIC_ONLY,
    BOTH
}

data class MusicTrack(
    val id: String,
    val title: String,
    val assetUri: String
)

data class SceneItem(
    val id: String,
    val categoryId: String,
    val title: String,
    val subtitle: String,
    val visualType: VisualType,
    val visualUri: String,
    val thumbnailUri: String,
    val ambienceAudioUri: String?,
    val ambienceLabel: String,
    val defaultAmbienceVolume: Float,
    val musicTracks: List<MusicTrack>,
    val defaultMusicVolume: Float,
    val defaultAudioMode: AudioMode,
    val accentHex: String
) {
    val hasAmbienceAudio: Boolean
        get() = !ambienceAudioUri.isNullOrBlank()

    val hasMusic: Boolean
        get() = musicTracks.isNotEmpty()
}

data class AmbienceCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconKey: String,
    val accentHex: String,
    val visibleFromMonthDay: String? = null,
    val visibleUntilMonthDay: String? = null,
    val scenes: List<SceneItem>
)

data class AmbienceCatalog(
    val version: Int,
    val categories: List<AmbienceCategory>
)
