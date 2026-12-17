package com.faysoft.tvambience.data.repository

import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.MusicTrack
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import org.json.JSONArray
import org.json.JSONObject

data class RemoteCategoryEntry(
    val category: AmbienceCategory,
    val translations: Map<String, Pair<String, String>> = emptyMap(),
    val sceneEntries: List<RemoteSceneEntry> = emptyList()
)

data class RemoteSceneEntry(
    val scene: SceneItem,
    val translations: Map<String, Pair<String, String>> = emptyMap(),
    val trackTranslations: Map<String, Map<String, String>> = emptyMap()
)

data class RemoteMusicTrackEntry(
    val categoryIds: List<String>,
    val track: MusicTrack,
    val translations: Map<String, String> = emptyMap()
)

data class RemoteCatalogPayload(
    val version: Int = 1,
    val mediaBaseUrl: String = "",
    val categories: List<RemoteCategoryEntry> = emptyList(),
    val extraScenes: List<RemoteSceneEntry> = emptyList(),
    val extraMusicTracks: List<RemoteMusicTrackEntry> = emptyList()
)

object RemoteCatalogParser {

    fun resolveMediaUri(raw: String, mediaBaseUrl: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val lower = trimmed.lowercase()
        if (lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("asset:///") ||
            lower.startsWith("file://") ||
            lower.startsWith("content://")
        ) {
            return trimmed
        }
        val base = mediaBaseUrl.trim().trimEnd('/')
        if (base.isEmpty()) return trimmed
        return "$base/${trimmed.trimStart('/')}"
    }

    fun parse(jsonString: String): RemoteCatalogPayload {
        val root = JSONObject(jsonString)
        val version = root.optInt("version", 1)
        val mediaBaseUrl = root.optString("mediaBaseUrl", "").trim().trimEnd('/')

        val categories = buildList {
            val arr = root.optJSONArray("categories") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(parseCategoryEntry(obj, mediaBaseUrl))
            }
        }

        val extraScenes = buildList {
            val arr = root.optJSONArray("extraScenes") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val catId = obj.optString("categoryId", "").trim()
                if (catId.isNotEmpty()) {
                    add(
                        parseSceneEntry(
                            obj = obj,
                            categoryId = catId,
                            fallbackAccentHex = obj.optString("accentHex", "#FF9A4A"),
                            mediaBaseUrl = mediaBaseUrl
                        )
                    )
                }
            }
        }

        val extraMusicTracks = buildList {
            val arr = root.optJSONArray("extraMusicTracks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val catIdsArray = obj.optJSONArray("categoryIds") ?: JSONArray()
                val categoryIds = buildList {
                    for (j in 0 until catIdsArray.length()) {
                        catIdsArray.optString(j).trim().takeIf { it.isNotEmpty() }?.let(::add)
                    }
                }
                val id = obj.optString("id", "").trim()
                val title = obj.optString("title", "").trim()
                val assetUri = resolveMediaUri(obj.optString("assetUri", ""), mediaBaseUrl)
                if (id.isNotEmpty() && title.isNotEmpty() && assetUri.isNotEmpty()) {
                    add(
                        RemoteMusicTrackEntry(
                            categoryIds = categoryIds,
                            track = MusicTrack(id = id, title = title, assetUri = assetUri),
                            translations = parseStringMap(obj.optJSONObject("translations"))
                        )
                    )
                }
            }
        }

        return RemoteCatalogPayload(
            version = version,
            mediaBaseUrl = mediaBaseUrl,
            categories = categories,
            extraScenes = extraScenes,
            extraMusicTracks = extraMusicTracks
        )
    }

    private fun parseCategoryEntry(obj: JSONObject, mediaBaseUrl: String): RemoteCategoryEntry {
        val categoryId = obj.getString("id")
        val accentHex = obj.optString("accentHex", "#FF9A4A")
        val scenesArray = obj.optJSONArray("scenes") ?: JSONArray()
        val parsedSceneEntries = buildList {
            for (i in 0 until scenesArray.length()) {
                val sceneObj = scenesArray.optJSONObject(i) ?: continue
                add(parseSceneEntry(sceneObj, categoryId, accentHex, mediaBaseUrl))
            }
        }
        val visibleFrom = obj.optString("visibleFromMonthDay", "").trim().ifEmpty { null }
        val visibleUntil = obj.optString("visibleUntilMonthDay", "").trim().ifEmpty { null }
        val category = AmbienceCategory(
            id = categoryId,
            title = obj.getString("title"),
            subtitle = obj.optString("subtitle", ""),
            iconKey = obj.optString("iconKey", "FIREPLACE"),
            accentHex = accentHex,
            visibleFromMonthDay = visibleFrom,
            visibleUntilMonthDay = visibleUntil,
            scenes = parsedSceneEntries.map { it.scene }
        )
        return RemoteCategoryEntry(
            category = category,
            translations = parsePairMap(obj.optJSONObject("translations")),
            sceneEntries = parsedSceneEntries
        )
    }

    private fun parseSceneEntry(
        obj: JSONObject,
        categoryId: String,
        fallbackAccentHex: String,
        mediaBaseUrl: String
    ): RemoteSceneEntry {
        val visualType = runCatching {
            VisualType.valueOf(obj.optString("visualType", "IMAGE").uppercase())
        }.getOrDefault(VisualType.IMAGE)

        val defaultAudioMode = runCatching {
            AudioMode.valueOf(obj.optString("defaultAudioMode", "BOTH").uppercase())
        }.getOrDefault(AudioMode.BOTH)

        val visualUri = resolveMediaUri(obj.getString("visualUri"), mediaBaseUrl)
        val rawThumb = obj.optString("thumbnailUri", "").trim()
        val thumbnailUri = if (rawThumb.isEmpty()) visualUri else resolveMediaUri(rawThumb, mediaBaseUrl)

        val rawAmbienceUri = obj.optString("ambienceAudioUri", "").trim()
        val ambienceAudioUri = if (rawAmbienceUri.isEmpty()) null else resolveMediaUri(rawAmbienceUri, mediaBaseUrl)

        val trackTranslations = mutableMapOf<String, Map<String, String>>()
        val musicArray = obj.optJSONArray("musicTracks") ?: JSONArray()
        val musicTracks = buildList {
            for (i in 0 until musicArray.length()) {
                val trackObj = musicArray.optJSONObject(i) ?: continue
                val id = trackObj.optString("id", "").trim()
                val title = trackObj.optString("title", "").trim()
                val uri = resolveMediaUri(trackObj.optString("assetUri", ""), mediaBaseUrl)
                if (id.isNotEmpty() && title.isNotEmpty() && uri.isNotEmpty()) {
                    add(MusicTrack(id = id, title = title, assetUri = uri))
                    val tMap = parseStringMap(trackObj.optJSONObject("translations"))
                    if (tMap.isNotEmpty()) {
                        trackTranslations[id] = tMap
                    }
                }
            }
        }

        val scene = SceneItem(
            id = obj.getString("id"),
            categoryId = categoryId,
            title = obj.getString("title"),
            subtitle = obj.optString("subtitle", ""),
            visualType = visualType,
            visualUri = visualUri,
            thumbnailUri = thumbnailUri,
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

        return RemoteSceneEntry(
            scene = scene,
            translations = parsePairMap(obj.optJSONObject("translations")),
            trackTranslations = trackTranslations
        )
    }

    private fun parsePairMap(obj: JSONObject?): Map<String, Pair<String, String>> {
        if (obj == null) return emptyMap()
        val out = LinkedHashMap<String, Pair<String, String>>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val lang = keys.next().lowercase()
            val arr = obj.optJSONArray(lang) ?: continue
            if (arr.length() >= 2) {
                out[lang] = arr.optString(0) to arr.optString(1)
            }
        }
        return out
    }

    private fun parseStringMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val out = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val lang = keys.next().lowercase()
            val value = obj.optString(lang, "").trim()
            if (value.isNotEmpty()) {
                out[lang] = value
            }
        }
        return out
    }
}

object RemoteCatalogMerger {

    fun merge(
        localCatalog: AmbienceCatalog,
        remote: RemoteCatalogPayload?,
        langCode: String,
        includeRemoteMedia: Boolean
    ): AmbienceCatalog {
        if (remote == null || !includeRemoteMedia) {
            return localCatalog
        }

        val normalizedLang = langCode.lowercase()
        val extrasByCategory = remote.extraScenes.groupBy { it.scene.categoryId }

        val updatedExistingCategories = localCatalog.categories.map { category ->
            val existingIds = category.scenes.mapTo(HashSet()) { it.id }
            val extraForCat = extrasByCategory[category.id].orEmpty()
                .filter { it.scene.id !in existingIds }
                .map { localizeRemoteScene(it, normalizedLang) }

            val matchingExtraTracks = remote.extraMusicTracks
                .filter { it.categoryIds.isEmpty() || category.id in it.categoryIds }
                .map { entry ->
                    val localizedTitle = entry.translations[normalizedLang]
                        ?: entry.translations["en"]
                        ?: entry.track.title
                    entry.track.copy(title = localizedTitle)
                }

            val baseScenes = if (extraForCat.isEmpty()) category.scenes else category.scenes + extraForCat
            val finalScenes = if (matchingExtraTracks.isEmpty()) {
                baseScenes
            } else {
                baseScenes.map { scene ->
                    val existingTrackIds = scene.musicTracks.mapTo(HashSet()) { it.id }
                    val newTracks = matchingExtraTracks.filter { it.id !in existingTrackIds }
                    if (newTracks.isEmpty()) scene else scene.copy(musicTracks = scene.musicTracks + newTracks)
                }
            }

            category.copy(scenes = finalScenes)
        }

        val existingCategoryIds = updatedExistingCategories.mapTo(HashSet()) { it.id }
        val newCategories = remote.categories
            .filter { it.category.id !in existingCategoryIds }
            .map { entry ->
                val cat = entry.category
                val pair = entry.translations[normalizedLang] ?: entry.translations["en"]
                val localizedBaseScenes = if (entry.sceneEntries.isNotEmpty()) {
                    entry.sceneEntries.map { localizeRemoteScene(it, normalizedLang) }
                } else {
                    cat.scenes
                }
                val existingInnerIds = localizedBaseScenes.mapTo(HashSet()) { it.id }
                val extraInner = extrasByCategory[cat.id].orEmpty()
                    .filter { it.scene.id !in existingInnerIds }
                    .map { localizeRemoteScene(it, normalizedLang) }
                val combinedScenes = localizedBaseScenes + extraInner

                val extraTracks = remote.extraMusicTracks
                    .filter { it.categoryIds.isEmpty() || cat.id in it.categoryIds }
                    .map { tEntry ->
                        val tTitle = tEntry.translations[normalizedLang]
                            ?: tEntry.translations["en"]
                            ?: tEntry.track.title
                        tEntry.track.copy(title = tTitle)
                    }
                val mergedScenes = if (extraTracks.isEmpty()) {
                    combinedScenes
                } else {
                    combinedScenes.map { scene ->
                        val existingTrackIds = scene.musicTracks.mapTo(HashSet()) { it.id }
                        val addTracks = extraTracks.filter { it.id !in existingTrackIds }
                        if (addTracks.isEmpty()) scene else scene.copy(musicTracks = scene.musicTracks + addTracks)
                    }
                }
                cat.copy(
                    title = pair?.first?.takeIf { it.isNotBlank() } ?: cat.title,
                    subtitle = pair?.second?.takeIf { it.isNotBlank() } ?: cat.subtitle,
                    scenes = mergedScenes
                )
            }

        return localCatalog.copy(
            version = maxOf(localCatalog.version, remote.version),
            categories = updatedExistingCategories + newCategories
        )
    }

    private fun localizeRemoteScene(entry: RemoteSceneEntry, langCode: String): SceneItem {
        val scene = entry.scene
        val pair = entry.translations[langCode] ?: entry.translations["en"]
        val updatedTracks = if (entry.trackTranslations.isEmpty()) {
            scene.musicTracks
        } else {
            scene.musicTracks.map { track ->
                val map = entry.trackTranslations[track.id]
                val localizedTitle = map?.get(langCode) ?: map?.get("en") ?: track.title
                track.copy(title = localizedTitle)
            }
        }
        return scene.copy(
            title = pair?.first?.takeIf { it.isNotBlank() } ?: scene.title,
            subtitle = pair?.second?.takeIf { it.isNotBlank() } ?: scene.subtitle,
            musicTracks = updatedTracks
        )
    }
}
