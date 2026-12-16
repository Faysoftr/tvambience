package com.faysoft.tvambience.data.repository

import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.MusicTrack
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import org.json.JSONArray
import org.json.JSONObject

object CatalogParser {

    fun parse(jsonString: String): AmbienceCatalog {
        val root = JSONObject(jsonString)
        val version = root.optInt("version", 1)
        val categoriesArray = root.optJSONArray("categories") ?: JSONArray()
        val categories = buildList {
            for (i in 0 until categoriesArray.length()) {
                val catObj = categoriesArray.getJSONObject(i)
                add(parseCategory(catObj))
            }
        }
        return AmbienceCatalog(version = version, categories = categories)
    }

    private fun parseCategory(obj: JSONObject): AmbienceCategory {
        val categoryId = obj.getString("id")
        val accentHex = obj.optString("accentHex", "#FF9A4A")
        val scenesArray = obj.optJSONArray("scenes") ?: JSONArray()
        val scenes = buildList {
            for (i in 0 until scenesArray.length()) {
                add(parseScene(scenesArray.getJSONObject(i), categoryId, accentHex))
            }
        }
        val visibleFrom = obj.optString("visibleFromMonthDay", "").trim().ifEmpty { null }
        val visibleUntil = obj.optString("visibleUntilMonthDay", "").trim().ifEmpty { null }
        return AmbienceCategory(
            id = categoryId,
            title = obj.getString("title"),
            subtitle = obj.optString("subtitle", ""),
            iconKey = obj.optString("iconKey", "FIREPLACE"),
            accentHex = accentHex,
            visibleFromMonthDay = visibleFrom,
            visibleUntilMonthDay = visibleUntil,
            scenes = scenes
        )
    }

    private fun parseScene(
        obj: JSONObject,
        categoryId: String,
        fallbackAccentHex: String
    ): SceneItem {
        val visualType = runCatching {
            VisualType.valueOf(obj.optString("visualType", "VIDEO").uppercase())
        }.getOrDefault(VisualType.VIDEO)

        val defaultAudioMode = runCatching {
            AudioMode.valueOf(obj.optString("defaultAudioMode", "AMBIENCE_ONLY").uppercase())
        }.getOrDefault(AudioMode.AMBIENCE_ONLY)

        val rawAmbienceUri = obj.optString("ambienceAudioUri", "").trim()
        val ambienceAudioUri = rawAmbienceUri.ifEmpty { null }

        val musicArray = obj.optJSONArray("musicTracks") ?: JSONArray()
        val musicTracks = buildList {
            for (i in 0 until musicArray.length()) {
                val trackObj = musicArray.getJSONObject(i)
                add(
                    MusicTrack(
                        id = trackObj.getString("id"),
                        title = trackObj.getString("title"),
                        assetUri = trackObj.getString("assetUri")
                    )
                )
            }
        }

        return SceneItem(
            id = obj.getString("id"),
            categoryId = categoryId,
            title = obj.getString("title"),
            subtitle = obj.optString("subtitle", ""),
            visualType = visualType,
            visualUri = obj.getString("visualUri"),
            thumbnailUri = obj.optString("thumbnailUri", obj.getString("visualUri")),
            ambienceAudioUri = ambienceAudioUri,
            ambienceLabel = obj.optString("ambienceLabel", "Ortam Sesi"),
            defaultAmbienceVolume = obj.optDouble("defaultAmbienceVolume", 0.75)
                .toFloat()
                .coerceIn(0f, 1f),
            musicTracks = musicTracks,
            defaultMusicVolume = obj.optDouble("defaultMusicVolume", 0.5)
                .toFloat()
                .coerceIn(0f, 1f),
            defaultAudioMode = defaultAudioMode,
            accentHex = obj.optString("accentHex", fallbackAccentHex)
        )
    }
}
