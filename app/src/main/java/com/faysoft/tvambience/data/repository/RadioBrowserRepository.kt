package com.faysoft.tvambience.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val codec: String,
    val bitrate: Int,
    val countryCode: String,
    val tags: String
) {
    val badgeText: String
        get() = buildList {
            if (countryCode.isNotBlank()) add(countryCode)
            if (codec.isNotBlank()) add(codec)
            if (bitrate > 0) add("${bitrate}k")
        }.joinToString(" • ")
}

object RadioBrowserRepository {

    val QUICK_GENRES: List<String> = listOf(
        "disco",
        "lofi",
        "jazz",
        "piano",
        "chillout",
        "ambient",
        "80s",
        "classical",
        "deep house",
        "turkish"
    )

    private val MIRROR_HOSTS = listOf(
        "https://de1.api.radio-browser.info",
        "https://de2.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )

    private val UNSUPPORTED_EXTENSIONS = listOf(".m3u", ".m3u8", ".pls", ".asx", ".xspf")
    private val PREFERRED_CODECS = setOf("MP3", "AAC", "AAC+", "OGG", "OPUS", "FLAC", "")

    fun suggestedGenreForCategory(categoryId: String): String = when (categoryId) {
        "dance_party" -> "disco"
        "wine_lounge" -> "jazz"
        "romantic" -> "piano"
        "space", "solar_system", "fantasy_realms" -> "ambient"
        "warm_fire", "rain", "winter_snow", "christmas" -> "lofi"
        "sea_summer", "sunset", "clouds" -> "chillout"
        "spring_nature", "mountains", "landscapes", "cute_birds" -> "classical"
        else -> "lofi"
    }

    fun parseStationsJson(rawJson: String, limit: Int = 20): List<RadioStation> {
        if (rawJson.isBlank() || limit <= 0) return emptyList()
        val array = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val seenIds = mutableSetOf<String>()
        val seenUrls = mutableSetOf<String>()
        val results = ArrayList<RadioStation>(minOf(array.length(), limit))

        for (i in 0 until array.length()) {
            if (results.size >= limit) break
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim().replace(Regex("\\s+"), " ")
            if (name.isBlank()) continue

            val streamUrl = obj.optString("url_resolved")
                .ifBlank { obj.optString("url") }
                .trim()
            if (!streamUrl.startsWith("https://", ignoreCase = true)) continue

            val pathWithoutQuery = streamUrl.lowercase().substringBefore("?")
            if (UNSUPPORTED_EXTENSIONS.any { ext -> pathWithoutQuery.endsWith(ext) }) continue

            val codec = obj.optString("codec").trim().uppercase()
            if (codec.isNotEmpty() && codec !in PREFERRED_CODECS) continue

            val id = obj.optString("stationuuid").trim().ifBlank { streamUrl }
            val normalizedUrl = streamUrl.lowercase()
            if (!seenIds.add(id) || !seenUrls.add(normalizedUrl)) continue

            val bitrate = obj.optInt("bitrate", 0).coerceAtLeast(0)
            val countryCode = obj.optString("countrycode").trim().uppercase()
            val tags = obj.optString("tags").trim()

            results.add(
                RadioStation(
                    id = id,
                    name = name,
                    streamUrl = streamUrl,
                    codec = codec,
                    bitrate = bitrate,
                    countryCode = countryCode,
                    tags = tags
                )
            )
        }
        return results
    }

    private data class CachedSearch(
        val stations: List<RadioStation>,
        val cachedAtMs: Long
    )

    private const val CACHE_TTL_MS = 10L * 60L * 1000L
    private const val MAX_CACHE_ENTRIES = 24
    private val searchCache = ConcurrentHashMap<String, CachedSearch>()

    @Volatile
    private var preferredMirrorIndex: Int = 0

    internal fun clearCacheForTest() {
        searchCache.clear()
        preferredMirrorIndex = 0
    }

    suspend fun searchStations(query: String, limit: Int = 20): Result<List<RadioStation>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim().ifBlank { "lofi" }
            val cacheKey = "${trimmed.lowercase()}|$limit"
            val now = System.currentTimeMillis()
            val cached = searchCache[cacheKey]
            if (cached != null && (now - cached.cachedAtMs) < CACHE_TTL_MS) {
                return@withContext Result.success(cached.stations)
            }

            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val isLikelyTag = trimmed.split(Regex("\\s+")).size <= 2
            var lastError: Throwable? = null
            val startIdx = preferredMirrorIndex

            for (offset in MIRROR_HOSTS.indices) {
                val idx = (startIdx + offset) % MIRROR_HOSTS.size
                val host = MIRROR_HOSTS[idx]
                try {
                    val combined = ArrayList<RadioStation>(limit)
                    val seenIds = mutableSetOf<String>()
                    val seenUrls = mutableSetOf<String>()

                    fun appendUnique(items: List<RadioStation>) {
                        for (item in items) {
                            if (combined.size >= limit) break
                            if (seenIds.add(item.id) && seenUrls.add(item.streamUrl.lowercase())) {
                                combined.add(item)
                            }
                        }
                    }

                    if (isLikelyTag) {
                        val tagJson = fetchJson(
                            "$host/json/stations/search?tag=$encoded&hidebroken=true&order=clickcount&reverse=true&limit=40"
                        )
                        appendUnique(parseStationsJson(tagJson, limit = limit))
                    }

                    if (combined.size < 8) {
                        val nameJson = fetchJson(
                            "$host/json/stations/search?name=$encoded&hidebroken=true&order=clickcount&reverse=true&limit=40"
                        )
                        appendUnique(parseStationsJson(nameJson, limit = limit))
                    }

                    preferredMirrorIndex = idx
                    if (searchCache.size >= MAX_CACHE_ENTRIES) {
                        val oldestKey = searchCache.entries.minByOrNull { it.value.cachedAtMs }?.key
                        if (oldestKey != null) {
                            searchCache.remove(oldestKey)
                        }
                    }
                    searchCache[cacheKey] = CachedSearch(combined, now)
                    return@withContext Result.success(combined)
                } catch (e: Throwable) {
                    lastError = e
                }
            }

            Result.failure(lastError ?: IllegalStateException("All radio search mirrors failed"))
        }

    private fun fetchJson(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "OmniAtmosTV/1.0")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from $urlString")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
