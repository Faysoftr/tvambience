package com.faysoft.tvambience

import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.preferences.ClockStyle
import com.faysoft.tvambience.data.preferences.PreferenceListHelper
import com.faysoft.tvambience.data.preferences.UserPreferencesState
import com.faysoft.tvambience.data.repository.CatalogParser
import com.faysoft.tvambience.ui.home.HomeCatalogOrganizer
import com.faysoft.tvambience.ui.home.HomeFocusResolver
import com.faysoft.tvambience.ui.home.HomeMood
import com.faysoft.tvambience.ui.home.HomeSelectionState
import com.faysoft.tvambience.ui.player.KenBurnsMotion
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.contrastingOnAccent
import com.faysoft.tvambience.ui.theme.parseHexColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class ModernUiLogicTest {

    private fun loadCatalog() = CatalogParser.parse(
        (File("src/main/assets/catalog.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/catalog.json")).readText(Charsets.UTF_8)
    )

    @Test
    fun moodOrganizer_coversAllCatalogCategoriesAndVirtualShelves() {
        val catalog = loadCatalog()

        // Every real category maps to a specific non-ALL mood
        for (category in catalog.categories) {
            assertNotEquals(
                "Category ${category.id} should map to a specific mood",
                HomeMood.ALL,
                HomeCatalogOrganizer.moodForCategory(category.id)
            )
        }

        // ALL without favorites/recents mirrors raw categories
        val plainAll = HomeCatalogOrganizer.buildDisplayedCatalog(
            catalog = catalog,
            mood = HomeMood.ALL,
            favoriteIds = emptyList(),
            recentIds = emptyList(),
            favoritesTitle = "Favorilerim",
            recentsTitle = "Son İzlenenler"
        )
        assertEquals(catalog.categories.size, plainAll.categories.size)

        // ALL with favorites/recents prepends only valid visible scenes
        val firstSceneId = catalog.categories[1].scenes[0].id
        val secondSceneId = catalog.categories[2].scenes[1].id
        val enrichedAll = HomeCatalogOrganizer.buildDisplayedCatalog(
            catalog = catalog,
            mood = HomeMood.ALL,
            favoriteIds = listOf(firstSceneId, "nonexistent_scene"),
            recentIds = listOf(secondSceneId),
            favoritesTitle = "Favorilerim",
            recentsTitle = "Son İzlenenler"
        )
        assertEquals(catalog.categories.size + 2, enrichedAll.categories.size)
        assertEquals(HomeCatalogOrganizer.FAVORITES_CATEGORY_ID, enrichedAll.categories[0].id)
        assertEquals(listOf(firstSceneId), enrichedAll.categories[0].scenes.map { it.id })
        assertEquals(HomeCatalogOrganizer.RECENTS_CATEGORY_ID, enrichedAll.categories[1].id)
        assertEquals(listOf(secondSceneId), enrichedAll.categories[1].scenes.map { it.id })

        // Specific mood partitions sum cleanly to total category count
        val moodCountSum = listOf(
            HomeMood.COZY_LOUNGE,
            HomeMood.NATURE_SEASONS,
            HomeMood.ANIMALS,
            HomeMood.COSMOS_EPIC
        ).sumOf { mood ->
            HomeCatalogOrganizer.buildDisplayedCatalog(
                catalog = catalog,
                mood = mood,
                favoriteIds = listOf(firstSceneId),
                recentIds = listOf(secondSceneId),
                favoritesTitle = "Favorilerim",
                recentsTitle = "Son İzlenenler"
            ).categories.size
        }
        assertEquals(catalog.categories.size, moodCountSum)
    }

    @Test
    fun surpriseScene_excludesCurrentSceneAndRespectsTimeOfDay() {
        val catalog = loadCatalog()
        val firstEvening = HomeCatalogOrganizer.pickSurpriseScene(
            catalog = catalog,
            excludeSceneId = null,
            hourOfDay = 21,
            randomIndex = { 0 }
        )
        assertNotNull(firstEvening)

        val secondEvening = HomeCatalogOrganizer.pickSurpriseScene(
            catalog = catalog,
            excludeSceneId = firstEvening?.id,
            hourOfDay = 21,
            randomIndex = { 0 }
        )
        assertNotNull(secondEvening)
        assertNotEquals(firstEvening?.id, secondEvening?.id)

        val dayPick = HomeCatalogOrganizer.pickSurpriseScene(
            catalog = catalog,
            excludeSceneId = null,
            hourOfDay = 11,
            randomIndex = { 0 }
        )
        assertNotNull(dayPick)
    }

    @Test
    fun focusResolver_resolvesVirtualFavoritesWithoutSlideshowOffset() {
        val catalog = loadCatalog()
        val favA = catalog.categories[1].scenes[0]
        val favB = catalog.categories[2].scenes[2]
        val displayed = HomeCatalogOrganizer.buildDisplayedCatalog(
            catalog = catalog,
            mood = HomeMood.ALL,
            favoriteIds = listOf(favA.id, favB.id),
            recentIds = emptyList(),
            favoritesTitle = "Favorilerim",
            recentsTitle = "Son İzlenenler"
        )

        val target = HomeFocusResolver.resolve(
            catalog = displayed,
            selection = HomeSelectionState(
                categoryId = HomeCatalogOrganizer.FAVORITES_CATEGORY_ID,
                sceneId = favB.id,
                isSlideshowCard = false
            )
        )
        assertEquals(0, target.categoryIndex)
        assertEquals(1, target.rowItemIndex)
        assertEquals(favB.id, target.scene?.id)
        assertFalse(target.isSlideshowCard)
    }

    @Test
    fun preferenceHelpers_handleFavoritesRecentsDimmerAndClockModes() {
        val fav1 = PreferenceListHelper.toggleFavorite(emptyList(), "scene_1")
        val fav2 = PreferenceListHelper.toggleFavorite(fav1, "scene_2")
        assertEquals(listOf("scene_2", "scene_1"), fav2)
        val fav3 = PreferenceListHelper.toggleFavorite(fav2, "scene_2")
        assertEquals(listOf("scene_1"), fav3)

        val rec1 = PreferenceListHelper.recordRecent(listOf("a", "b", "c"), "b", maxSize = 3)
        assertEquals(listOf("b", "a", "c"), rec1)
        val rec2 = PreferenceListHelper.recordRecent(rec1, "d", maxSize = 3)
        assertEquals(listOf("d", "b", "a"), rec2)

        val encoded = PreferenceListHelper.encodeIds(listOf(" x ", "y", "x", ""))
        assertEquals("x,y", encoded)
        assertEquals(listOf("x", "y"), PreferenceListHelper.decodeIds(" x , y , x , "))

        assertEquals(0.25f, PreferenceListHelper.nextDimmerLevel(0f), 0.001f)
        assertEquals(0.45f, PreferenceListHelper.nextDimmerLevel(0.25f), 0.001f)
        assertEquals(0.65f, PreferenceListHelper.nextDimmerLevel(0.45f), 0.001f)
        assertEquals(0f, PreferenceListHelper.nextDimmerLevel(0.65f), 0.001f)

        val m1 = PreferenceListHelper.nextClockMode(false, ClockStyle.CORNER_MINIMAL)
        assertEquals(true to ClockStyle.CORNER_MINIMAL, m1)
        val m2 = PreferenceListHelper.nextClockMode(m1.first, m1.second)
        assertEquals(true to ClockStyle.CORNER_DATE, m2)
        val m3 = PreferenceListHelper.nextClockMode(m2.first, m2.second)
        assertEquals(true to ClockStyle.AMBIENT_LARGE, m3)
        val m4 = PreferenceListHelper.nextClockMode(m3.first, m3.second)
        assertEquals(false to ClockStyle.CORNER_MINIMAL, m4)
    }

    @Test
    fun kenBurnsMotion_staysWithinViewportBoundsAndOledShiftIsBounded() {
        for (slideIndex in 0..7) {
            for (step in 0..10) {
                val progress = step / 10f
                val t = KenBurnsMotion.computeKenBurns(progress, slideIndex)
                val maxHalfMargin = (t.scale - 1f) / 2f
                assertTrue("Scale must exceed 1f", t.scale > 1.02f)
                assertTrue(
                    "tx (${t.translationXFraction}) must stay inside margin ($maxHalfMargin)",
                    abs(t.translationXFraction) < maxHalfMargin
                )
                assertTrue(
                    "ty (${t.translationYFraction}) must stay inside margin ($maxHalfMargin)",
                    abs(t.translationYFraction) < maxHalfMargin
                )
            }
        }

        for (tick in -24L..24L) {
            val (dx, dy) = KenBurnsMotion.oledPixelShift(tick)
            assertTrue(dx in -6..6)
            assertTrue(dy in -4..4)
        }
    }

    @Test
    fun contrastingOnAccent_picksHighContrastInkAcrossCatalogAccents() {
        for (darkAccent in listOf("#E63946", "#FF5722", "#7C8BFF", "#D9607A")) {
            assertEquals(
                "Expected LightInk for $darkAccent",
                AmbienceColors.LightInk,
                contrastingOnAccent(parseHexColor(darkAccent))
            )
        }
        for (brightAccent in listOf("#FF9A4A", "#4CD4C0", "#6EE7B7", "#52D1FF")) {
            assertEquals(
                "Expected DarkInk for $brightAccent",
                AmbienceColors.DarkInk,
                contrastingOnAccent(parseHexColor(brightAccent))
            )
        }
    }

    @Test
    fun audioPreferences_updateModeAndVolumesCleanly() {
        assertEquals(15, PreferenceListHelper.nextSlideshowInterval(10))
        assertEquals(30, PreferenceListHelper.nextSlideshowInterval(15))
        assertEquals(60, PreferenceListHelper.nextSlideshowInterval(30))
        assertEquals(10, PreferenceListHelper.nextSlideshowInterval(60))
        assertEquals(10, PreferenceListHelper.nextSlideshowInterval(99))

        val initial = UserPreferencesState(
            preferredAudioMode = AudioMode.SILENT,
            preferredAmbienceVolume = 0f,
            preferredMusicVolume = 0.05f,
            hasCustomAudioPrefs = false
        )
        val bothEnabled = PreferenceListHelper.applyDefaultAudioMode(initial, AudioMode.BOTH)
        assertTrue(bothEnabled.hasCustomAudioPrefs)
        assertEquals(AudioMode.BOTH, bothEnabled.preferredAudioMode)
        assertEquals(0.2f, bothEnabled.preferredAmbienceVolume, 0.001f)
        assertEquals(0.2f, bothEnabled.preferredMusicVolume, 0.001f)

        val ambienceReducedToZero = PreferenceListHelper.adjustDefaultAmbienceVolume(
            PreferenceListHelper.adjustDefaultAmbienceVolume(bothEnabled, -0.10f),
            -0.10f
        )
        assertEquals(0f, ambienceReducedToZero.preferredAmbienceVolume, 0.001f)
        assertEquals(AudioMode.MUSIC_ONLY, ambienceReducedToZero.preferredAudioMode)

        val musicReducedToZero = PreferenceListHelper.adjustDefaultMusicVolume(
            PreferenceListHelper.adjustDefaultMusicVolume(ambienceReducedToZero, -0.10f),
            -0.10f
        )
        assertEquals(0f, musicReducedToZero.preferredMusicVolume, 0.001f)
        assertEquals(AudioMode.SILENT, musicReducedToZero.preferredAudioMode)

        val ambienceRaisedFromSilent = PreferenceListHelper.adjustDefaultAmbienceVolume(musicReducedToZero, 0.15f)
        assertEquals(0.15f, ambienceRaisedFromSilent.preferredAmbienceVolume, 0.001f)
        assertEquals(AudioMode.AMBIENCE_ONLY, ambienceRaisedFromSilent.preferredAudioMode)

        val bothRestored = PreferenceListHelper.adjustDefaultMusicVolume(ambienceRaisedFromSilent, 0.25f)
        assertEquals(0.25f, bothRestored.preferredMusicVolume, 0.001f)
        assertEquals(AudioMode.BOTH, bothRestored.preferredAudioMode)
    }
}
