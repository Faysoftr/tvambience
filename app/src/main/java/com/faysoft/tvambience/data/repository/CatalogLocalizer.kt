package com.faysoft.tvambience.data.repository

import android.content.Context
import com.faysoft.tvambience.R
import com.faysoft.tvambience.data.model.AmbienceCatalog
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

object CatalogLocalizer {

    private val categoryStringMap: Map<String, Pair<Int, Int>> = mapOf(
        "christmas" to (R.string.cat_christmas_title to R.string.cat_christmas_subtitle),
        "warm_fire" to (R.string.cat_warm_fire_title to R.string.cat_warm_fire_subtitle),
        "winter_snow" to (R.string.cat_winter_snow_title to R.string.cat_winter_snow_subtitle),
        "sea_summer" to (R.string.cat_sea_summer_title to R.string.cat_sea_summer_subtitle),
        "spring_nature" to (R.string.cat_spring_nature_title to R.string.cat_spring_nature_subtitle),
        "wine_lounge" to (R.string.cat_wine_lounge_title to R.string.cat_wine_lounge_subtitle),
        "romantic" to (R.string.cat_romantic_title to R.string.cat_romantic_subtitle),
        "dance_party" to (R.string.cat_dance_party_title to R.string.cat_dance_party_subtitle),
        "fantasy_realms" to (R.string.cat_fantasy_realms_title to R.string.cat_fantasy_realms_subtitle),
        "cute_animals" to (R.string.cat_cute_animals_title to R.string.cat_cute_animals_subtitle),
        "wild_predators" to (R.string.cat_wild_predators_title to R.string.cat_wild_predators_subtitle),
        "birds_of_prey" to (R.string.cat_birds_of_prey_title to R.string.cat_birds_of_prey_subtitle),
        "cute_birds" to (R.string.cat_cute_birds_title to R.string.cat_cute_birds_subtitle),
        "landscapes" to (R.string.cat_landscapes_title to R.string.cat_landscapes_subtitle),
        "space" to (R.string.cat_space_title to R.string.cat_space_subtitle),
        "solar_system" to (R.string.cat_solar_system_title to R.string.cat_solar_system_subtitle),
        "volcano" to (R.string.cat_volcano_title to R.string.cat_volcano_subtitle),
        "sunset" to (R.string.cat_sunset_title to R.string.cat_sunset_subtitle),
        "clouds" to (R.string.cat_clouds_title to R.string.cat_clouds_subtitle),
        "mountains" to (R.string.cat_mountains_title to R.string.cat_mountains_subtitle),
        "rain" to (R.string.cat_rain_title to R.string.cat_rain_subtitle)
    )

    private val ambienceLabelMap: Map<String, Int> = mapOf(
        "Ateş Çıtırtısı" to R.string.amb_fire_crackle,
        "Camda Yağmur" to R.string.amb_rain_window,
        "Dalga Sesi" to R.string.amb_ocean_waves,
        "Derin Okyanus" to R.string.amb_deep_ocean,
        "Doğa & Rüzgar" to R.string.amb_nature_wind,
        "Durgun Su" to R.string.amb_calm_water,
        "Gece Dalgaları" to R.string.amb_night_waves,
        "Gökyüzü Esintisi" to R.string.amb_sky_breeze,
        "Kamp Ateşi" to R.string.amb_campfire,
        "Kozmik Derinlik" to R.string.amb_cosmic_depth,
        "Kozmik Rüzgar" to R.string.amb_cosmic_wind,
        "Kumsal Dalgaları" to R.string.amb_beach_waves,
        "Kuş Sesleri" to R.string.amb_birdsong,
        "Kış Rüzgarı" to R.string.amb_winter_wind,
        "Lav & Ateş" to R.string.amb_lava_fire,
        "Orman & Kuşlar" to R.string.amb_forest_birds,
        "Sakin Gece" to R.string.amb_calm_night,
        "Sıcak Ortam" to R.string.amb_warm_ambience,
        "Vahşi Rüzgar" to R.string.amb_wild_wind,
        "Yağmur & Gök Gürültüsü" to R.string.amb_rain_thunder,
        "Zirve Rüzgarı" to R.string.amb_summit_wind,
        "Şelale & Dere" to R.string.amb_waterfall_stream,
        "Şömine & Kış" to R.string.amb_fireplace_winter
    )

    private val trackTitleMap: Map<String, Int> = mapOf(
        "Bahar Chill" to R.string.track_spring_chill,
        "Sahil Chill" to R.string.track_beach_chill,
        "Sakin Akustik" to R.string.track_calm_acoustic,
        "Yumuşak Akustik" to R.string.track_soft_acoustic,
        "Deep House Ritim" to R.string.track_deep_house,
        "Epik Melodi" to R.string.track_epic_melody,
        "Kozmik Melodi" to R.string.track_cosmic_melody,
        "Romantik Melodi" to R.string.track_romantic_melody,
        "Sakin Melodi" to R.string.track_calm_melody,
        "Derin Piyano" to R.string.track_deep_piano,
        "Sabah Piyanosu" to R.string.track_morning_piano,
        "Sıcak Piyano" to R.string.track_warm_piano,
        "Yüksek Piyano" to R.string.track_uplifting_piano,
        "Yıldız Piyanosu" to R.string.track_starlight_piano,
        "Akşam Cazı" to R.string.track_evening_jazz
    )

    private val sceneTranslationsCache = ConcurrentHashMap<String, Map<String, Pair<String, String>>>()

    fun localize(
        catalog: AmbienceCatalog,
        langCode: String,
        localizedContext: Context
    ): AmbienceCatalog {
        if (langCode.equals("tr", ignoreCase = true)) {
            return catalog
        }

        val sceneStrings = loadSceneStrings(localizedContext, langCode)
        val englishFallback = if (!langCode.equals("en", ignoreCase = true)) {
            loadSceneStrings(localizedContext, "en")
        } else {
            emptyMap()
        }

        val localizedCategories = catalog.categories.map { category ->
            val catRes = categoryStringMap[category.id]
            val catTitle = catRes?.first?.let { localizedContext.getString(it) } ?: category.title
            val catSubtitle = catRes?.second?.let { localizedContext.getString(it) } ?: category.subtitle

            val localizedScenes = category.scenes.map { scene ->
                val pair = sceneStrings[scene.id] ?: englishFallback[scene.id]
                val localizedAmbience = ambienceLabelMap[scene.ambienceLabel]
                    ?.let { localizedContext.getString(it) }
                    ?: scene.ambienceLabel
                val localizedTracks = scene.musicTracks.map { track ->
                    val translatedTrackTitle = trackTitleMap[track.title]
                        ?.let { localizedContext.getString(it) }
                        ?: track.title
                    track.copy(title = translatedTrackTitle)
                }

                scene.copy(
                    title = pair?.first?.takeIf { it.isNotBlank() } ?: scene.title,
                    subtitle = pair?.second?.takeIf { it.isNotBlank() } ?: scene.subtitle,
                    ambienceLabel = localizedAmbience,
                    musicTracks = localizedTracks
                )
            }

            category.copy(
                title = catTitle,
                subtitle = catSubtitle,
                scenes = localizedScenes
            )
        }

        return catalog.copy(categories = localizedCategories)
    }

    fun localizeAudioLabelsAndTracks(
        catalog: AmbienceCatalog,
        langCode: String,
        localizedContext: Context
    ): AmbienceCatalog {
        if (langCode.equals("tr", ignoreCase = true)) {
            return catalog
        }
        val localizedCategories = catalog.categories.map { category ->
            val localizedScenes = category.scenes.map { scene ->
                val localizedAmbience = ambienceLabelMap[scene.ambienceLabel]
                    ?.let { localizedContext.getString(it) }
                    ?: scene.ambienceLabel
                val localizedTracks = scene.musicTracks.map { track ->
                    val translatedTitle = trackTitleMap[track.title]
                        ?.let { localizedContext.getString(it) }
                        ?: track.title
                    track.copy(title = translatedTitle)
                }
                scene.copy(
                    ambienceLabel = localizedAmbience,
                    musicTracks = localizedTracks
                )
            }
            category.copy(scenes = localizedScenes)
        }
        return catalog.copy(categories = localizedCategories)
    }

    private fun loadSceneStrings(context: Context, langCode: String): Map<String, Pair<String, String>> {
        val key = langCode.lowercase()
        sceneTranslationsCache[key]?.let { return it }

        val parsed = runCatching {
            val raw = context.assets.open("i18n/scenes_$key.json")
                .bufferedReader()
                .use { it.readText() }
            parseSceneTranslations(raw)
        }.getOrDefault(emptyMap())

        if (parsed.isNotEmpty()) {
            sceneTranslationsCache[key] = parsed
        }
        return parsed
    }

    internal fun parseSceneTranslations(rawJson: String): Map<String, Pair<String, String>> {
        val root = JSONObject(rawJson)
        val result = HashMap<String, Pair<String, String>>(root.length())
        val keys = root.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val arr = root.optJSONArray(id) ?: continue
            if (arr.length() >= 2) {
                result[id] = arr.optString(0) to arr.optString(1)
            }
        }
        return result
    }
}
