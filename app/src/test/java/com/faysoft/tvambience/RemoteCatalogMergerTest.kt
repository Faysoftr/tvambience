package com.faysoft.tvambience

import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.repository.CatalogParser
import com.faysoft.tvambience.data.repository.RemoteCatalogMerger
import com.faysoft.tvambience.data.repository.RemoteCatalogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RemoteCatalogMergerTest {

    private fun resolveWorkspaceRoot(): File {
        val direct = File("remote/remote_catalog.json")
        if (direct.exists()) return File(".")
        val parent = File("../remote/remote_catalog.json")
        if (parent.exists()) return File("..")
        error("Could not locate remote/remote_catalog.json from ${File(".").absolutePath}")
    }

    private fun loadLocalCatalog() = CatalogParser.parse(
        (File("src/main/assets/catalog.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/catalog.json")).readText(Charsets.UTF_8)
    )

    @Test
    fun resolveMediaUri_handlesRelativeAndAbsoluteSchemesCleanly() {
        val base = "https://pub-f8b15cfc24a440bd84259fa4d3efb6e2.r2.dev"
        assertEquals(
            "$base/images/warm_11.webp",
            RemoteCatalogParser.resolveMediaUri("images/warm_11.webp", "$base/")
        )
        assertEquals(
            "$base/videos/fire_loop.mp4",
            RemoteCatalogParser.resolveMediaUri("/videos/fire_loop.mp4", base)
        )
        assertEquals(
            "https://cdn.example.com/a.jpg",
            RemoteCatalogParser.resolveMediaUri("https://cdn.example.com/a.jpg", base)
        )
        assertEquals(
            "asset:///media/audio/ambience_fire.m4a",
            RemoteCatalogParser.resolveMediaUri("asset:///media/audio/ambience_fire.m4a", base)
        )
        assertEquals(
            "file:///android_asset/media/image/warm_fire_01.jpg",
            RemoteCatalogParser.resolveMediaUri("file:///android_asset/media/image/warm_fire_01.jpg", base)
        )
    }

    @Test
    fun merge_keepsAllLocalScenesOfflineAndAppendsRemoteMediaAndTranslationsOnline() {
        val local = loadLocalCatalog()
        val warmFireLocalCount = local.categories.first { it.id == "warm_fire" }.scenes.size
        assertTrue(warmFireLocalCount >= 10)

        val remoteJson = """
            {
              "version": 2,
              "mediaBaseUrl": "https://pub-f8b15cfc24a440bd84259fa4d3efb6e2.r2.dev",
              "categories": [
                {
                  "id": "zen_temple",
                  "title": "Zen Tapınağı",
                  "subtitle": "Sakin bahçe ve su sesi",
                  "iconKey": "NATURE",
                  "accentHex": "#6EE7B7",
                  "translations": {
                    "en": ["Zen Sanctuary", "Peaceful stone garden & water"]
                  },
                  "scenes": [
                    {
                      "id": "zen_remote_01",
                      "title": "Yağmurda Zen Bahçesi",
                      "subtitle": "Taş fener ve bambu yağmuru",
                      "visualType": "VIDEO",
                      "visualUri": "videos/zen_rain.mp4",
                      "thumbnailUri": "thumbs/zen_rain.webp",
                      "ambienceAudioUri": "asset:///media/audio/ambience_rain.m4a",
                      "ambienceLabel": "Camda Yağmur",
                      "defaultAudioMode": "BOTH",
                      "musicTracks": [
                        {
                          "id": "zen_flute_01",
                          "title": "Bambu Flüt",
                          "assetUri": "audio/zen_flute.m4a",
                          "translations": {
                            "en": "Bamboo Flute"
                          }
                        }
                      ],
                      "translations": {
                        "en": ["Zen Garden in Rain", "Stone lantern and bamboo rainfall"]
                      }
                    }
                  ]
                }
              ],
              "extraScenes": [
                {
                  "categoryId": "warm_fire",
                  "id": "warm_fire_remote_video_01",
                  "title": "Canlı Taş Şömine",
                  "subtitle": "Döngülü gerçek şömine videosu",
                  "visualType": "VIDEO",
                  "visualUri": "videos/fireplace_loop.mp4",
                  "thumbnailUri": "thumbs/fireplace_loop.webp",
                  "ambienceAudioUri": "asset:///media/audio/ambience_fire.m4a",
                  "ambienceLabel": "Ateş Çıtırtısı",
                  "translations": {
                    "en": ["Live Stone Hearth", "Seamless looping fireplace video"]
                  }
                }
              ],
              "extraMusicTracks": [
                {
                  "categoryIds": ["warm_fire"],
                  "id": "suno_ember_glow",
                  "title": "Köz Işığı",
                  "assetUri": "audio/ember_glow.m4a",
                  "translations": {
                    "en": "Ember Glow"
                  }
                }
              ]
            }
        """.trimIndent()

        val payload = RemoteCatalogParser.parse(remoteJson)

        // Offline: remote media & categories stay hidden, all 10+ local scenes stay intact
        val offline = RemoteCatalogMerger.merge(
            localCatalog = local,
            remote = payload,
            langCode = "en",
            includeRemoteMedia = false
        )
        assertEquals(local.categories.size, offline.categories.size)
        assertEquals(warmFireLocalCount, offline.categories.first { it.id == "warm_fire" }.scenes.size)

        // Online: English translations + R2 URLs + extra track merged cleanly
        val onlineEn = RemoteCatalogMerger.merge(
            localCatalog = local,
            remote = payload,
            langCode = "en",
            includeRemoteMedia = true
        )
        assertEquals(local.categories.size + 1, onlineEn.categories.size)

        val warmFireEn = onlineEn.categories.first { it.id == "warm_fire" }
        assertEquals(warmFireLocalCount + 1, warmFireEn.scenes.size)

        val addedVideo = warmFireEn.scenes.last()
        assertEquals("warm_fire_remote_video_01", addedVideo.id)
        assertEquals(VisualType.VIDEO, addedVideo.visualType)
        assertEquals("Live Stone Hearth", addedVideo.title)
        assertEquals(
            "https://pub-f8b15cfc24a440bd84259fa4d3efb6e2.r2.dev/videos/fireplace_loop.mp4",
            addedVideo.visualUri
        )
        assertEquals(AudioMode.BOTH, addedVideo.defaultAudioMode)
        assertTrue(addedVideo.musicTracks.any { it.id == "suno_ember_glow" && it.title == "Ember Glow" })

        val addedCategoryEn = onlineEn.categories.last()
        assertEquals("zen_temple", addedCategoryEn.id)
        assertEquals("Zen Sanctuary", addedCategoryEn.title)
        assertEquals(1, addedCategoryEn.scenes.size)
        val innerZenScene = addedCategoryEn.scenes.first()
        assertEquals("Zen Garden in Rain", innerZenScene.title)
        assertEquals("Stone lantern and bamboo rainfall", innerZenScene.subtitle)
        assertEquals("Bamboo Flute", innerZenScene.musicTracks.first().title)
    }

    @Test
    fun repoRemoteCatalogManifest_isValidJsonWithR2Url() {
        val root = resolveWorkspaceRoot()
        val manifestFile = File(root, "remote/remote_catalog.json")
        assertTrue("remote/remote_catalog.json must exist", manifestFile.exists())

        val payload = RemoteCatalogParser.parse(manifestFile.readText(Charsets.UTF_8))
        val expectedBaseUrl = "https://pub-f8b15cfc24a440bd84259fa4d3efb6e2.r2.dev"
        assertTrue("version must be >= 8", payload.version >= 8)
        assertEquals(expectedBaseUrl, payload.mediaBaseUrl)
        assertTrue("Expected at least 211 extraScenes", payload.extraScenes.size >= 211)

        val local = loadLocalCatalog()
        assertEquals(21, local.categories.size)
        val localSceneIds = local.categories.flatMap { cat -> cat.scenes.map { it.id } }.toSet()
        val remoteIds = payload.extraScenes.map { it.scene.id }
        assertEquals("Remote scene IDs must be unique", remoteIds.size, remoteIds.toSet().size)
        assertTrue("Remote scene IDs must not collide with local IDs", remoteIds.none { it in localSceneIds })

        val byCategory = payload.extraScenes.groupBy { it.scene.categoryId }
        local.categories.forEach { cat ->
            val scenesForCat = byCategory[cat.id].orEmpty()
            assertTrue("Category ${cat.id} must have >= 10 remote scenes", scenesForCat.size >= 10)
        }

        val warmFireVideo = payload.extraScenes.firstOrNull { it.scene.id == "warm_fire_video_01" }
        assertTrue("warm_fire_video_01 must exist as VIDEO", warmFireVideo != null && warmFireVideo.scene.visualType == VisualType.VIDEO)

        payload.extraScenes.forEach { entry ->
            val s = entry.scene
            if (s.visualType == VisualType.VIDEO) {
                assertTrue(
                    "VIDEO visualUri must resolve to R2 videos MP4: ${s.visualUri}",
                    s.visualUri.startsWith("$expectedBaseUrl/videos/") && s.visualUri.endsWith(".mp4")
                )
            } else {
                assertTrue(
                    "IMAGE visualUri must resolve to R2 images WebP: ${s.visualUri}",
                    s.visualUri.startsWith("$expectedBaseUrl/images/") && s.visualUri.endsWith(".webp")
                )
            }
            assertTrue(
                "thumbnailUri must resolve to R2 thumbs WebP: ${s.thumbnailUri}",
                s.thumbnailUri.startsWith("$expectedBaseUrl/thumbs/") && s.thumbnailUri.endsWith(".webp")
            )
            assertTrue("title must be non-blank for ${s.id}", s.title.isNotBlank())
            assertTrue("subtitle must be non-blank for ${s.id}", s.subtitle.isNotBlank())
            val trPair = entry.translations["tr"]
            val enPair = entry.translations["en"]
            assertTrue("tr translation required for ${s.id}", trPair != null && trPair.first.isNotBlank() && trPair.second.isNotBlank())
            assertTrue("en translation required for ${s.id}", enPair != null && enPair.first.isNotBlank() && enPair.second.isNotBlank())
        }

        val mergedTr = RemoteCatalogMerger.merge(local, payload, langCode = "tr", includeRemoteMedia = true)
        val mergedEn = RemoteCatalogMerger.merge(local, payload, langCode = "en", includeRemoteMedia = true)
        val offlineMerged = RemoteCatalogMerger.merge(local, payload, langCode = "tr", includeRemoteMedia = false)

        local.categories.forEach { localCat ->
            val trCat = mergedTr.categories.first { it.id == localCat.id }
            val enCat = mergedEn.categories.first { it.id == localCat.id }
            val offCat = offlineMerged.categories.first { it.id == localCat.id }

            val expectedRemoteCount = byCategory[localCat.id]!!.size
            assertEquals(localCat.scenes.size, offCat.scenes.size)
            assertEquals(localCat.scenes.size + expectedRemoteCount, trCat.scenes.size)
            assertEquals(localCat.scenes.size + expectedRemoteCount, enCat.scenes.size)

            val firstRemoteEntry = byCategory[localCat.id]!!.first()
            val trRemoteScene = trCat.scenes.first { it.id == firstRemoteEntry.scene.id }
            val enRemoteScene = enCat.scenes.first { it.id == firstRemoteEntry.scene.id }
            assertEquals(firstRemoteEntry.translations["tr"]!!.first, trRemoteScene.title)
            assertEquals(firstRemoteEntry.translations["en"]!!.first, enRemoteScene.title)
        }
    }
}
