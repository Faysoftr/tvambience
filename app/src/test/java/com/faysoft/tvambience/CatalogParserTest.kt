package com.faysoft.tvambience

import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.repository.CatalogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogParserTest {

    private fun resolveAssetsDir(): File {
        val direct = File("src/main/assets")
        if (direct.exists()) return direct
        val fromRoot = File("app/src/main/assets")
        if (fromRoot.exists()) return fromRoot
        error("Could not locate app/src/main/assets from ${File(".").absolutePath}")
    }

    private fun assetUriToRelativePath(uri: String): String = when {
        uri.startsWith("asset:///") -> uri.removePrefix("asset:///")
        uri.startsWith("file:///android_asset/") -> uri.removePrefix("file:///android_asset/")
        else -> error("Unexpected asset URI format: $uri")
    }

    @Test
    fun catalogJson_hasAllCategoriesScenesAndMatchingAssetFiles() {
        val assetsDir = resolveAssetsDir()
        val catalogFile = File(assetsDir, "catalog.json")
        assertTrue("catalog.json must exist", catalogFile.exists())

        val catalog = CatalogParser.parse(catalogFile.readText(Charsets.UTF_8))
        assertEquals(21, catalog.categories.size)

        val christmas = catalog.categories.firstOrNull { it.id == "christmas" }
        assertNotNull("christmas category must exist", christmas)
        assertEquals("11-15", christmas?.visibleFromMonthDay)
        assertEquals("01-02", christmas?.visibleUntilMonthDay)
        assertTrue((christmas?.scenes?.size ?: 0) >= 6)

        for (animalCatId in listOf("cute_animals", "wild_predators", "birds_of_prey", "cute_birds")) {
            val cat = catalog.categories.firstOrNull { it.id == animalCatId }
            assertNotNull("$animalCatId category must exist", cat)
            assertTrue("$animalCatId must have >= 4 scenes", (cat?.scenes?.size ?: 0) >= 4)
        }

        val fantasy = catalog.categories.firstOrNull { it.id == "fantasy_realms" }
        assertNotNull("fantasy_realms category must exist", fantasy)
        assertTrue((fantasy?.scenes?.size ?: 0) >= 7)

        val landscapes = catalog.categories.firstOrNull { it.id == "landscapes" }
        assertNotNull("landscapes category must exist", landscapes)
        assertTrue((landscapes?.scenes?.size ?: 0) >= 10)

        for (newCatId in listOf("space", "solar_system", "volcano", "sunset", "clouds", "mountains", "rain")) {
            val cat = catalog.categories.firstOrNull { it.id == newCatId }
            assertNotNull("$newCatId category must exist", cat)
            assertTrue("$newCatId must have >= 10 scenes", (cat?.scenes?.size ?: 0) >= 10)
        }

        for (category in catalog.categories) {
            assertTrue("Category ${category.id} must have >=10 scenes", category.scenes.size >= 10)
        }

        val allScenes = catalog.categories.flatMap { it.scenes }
        assertTrue("Expected at least 217 scenes", allScenes.size >= 217)
        assertTrue(allScenes.all { it.visualType == VisualType.IMAGE || it.visualType == VisualType.VIDEO })

        for (scene in allScenes) {
            assertTrue("Scene title empty: ${scene.id}", scene.title.isNotBlank())
            val visualFile = File(assetsDir, assetUriToRelativePath(scene.visualUri))
            assertTrue("Missing visual asset: ${visualFile.path}", visualFile.exists())

            val thumbFile = File(assetsDir, assetUriToRelativePath(scene.thumbnailUri))
            assertTrue("Missing thumbnail asset: ${thumbFile.path}", thumbFile.exists())

            scene.ambienceAudioUri?.let { uri ->
                val ambFile = File(assetsDir, assetUriToRelativePath(uri))
                assertTrue("Missing ambience audio: ${ambFile.path}", ambFile.exists())
            }
            for (track in scene.musicTracks) {
                val trackFile = File(assetsDir, assetUriToRelativePath(track.assetUri))
                assertTrue("Missing music track: ${trackFile.path}", trackFile.exists())
            }
        }
    }
}
