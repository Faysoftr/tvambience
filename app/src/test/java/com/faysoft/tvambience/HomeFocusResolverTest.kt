package com.faysoft.tvambience

import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.ui.home.HomeFocusResolver
import com.faysoft.tvambience.ui.home.HomeSelectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFocusResolverTest {

    private fun scene(id: String, catId: String, type: VisualType = VisualType.IMAGE): SceneItem =
        SceneItem(
            id = id,
            categoryId = catId,
            title = id,
            subtitle = "",
            visualType = type,
            visualUri = "file:///android_asset/$id.jpg",
            thumbnailUri = "file:///android_asset/$id.jpg",
            ambienceAudioUri = null,
            ambienceLabel = "",
            defaultAmbienceVolume = 0f,
            musicTracks = emptyList(),
            defaultMusicVolume = 0f,
            defaultAudioMode = AudioMode.SILENT,
            accentHex = "#FFFFFF"
        )

    private val sampleCatalog = AmbienceCatalog(
        version = 1,
        categories = listOf(
            AmbienceCategory(
                id = "top_theme",
                title = "Top",
                subtitle = "",
                iconKey = "FIREPLACE",
                accentHex = "#FF9A4A",
                scenes = listOf(
                    scene("t1", "top_theme"),
                    scene("t2", "top_theme")
                )
            ),
            AmbienceCategory(
                id = "bottom_theme",
                title = "Bottom",
                subtitle = "",
                iconKey = "SONGBIRD",
                accentHex = "#6EE7B7",
                scenes = listOf(
                    scene("b_vid", "bottom_theme", VisualType.VIDEO),
                    scene("b_img1", "bottom_theme", VisualType.IMAGE),
                    scene("b_img2", "bottom_theme", VisualType.IMAGE)
                )
            )
        )
    )

    @Test
    fun resolve_restoresBottomCategoryAndExactImageCard() {
        val target = HomeFocusResolver.resolve(
            catalog = sampleCatalog,
            selection = HomeSelectionState(
                categoryId = "bottom_theme",
                sceneId = "b_img2",
                isSlideshowCard = false
            )
        )

        assertEquals(1, target.categoryIndex)
        // Row order: [b_vid (0), slideshowCard (1), b_img1 (2), b_img2 (3)]
        assertEquals(3, target.rowItemIndex)
        assertEquals("b_img2", target.scene?.id)
        assertFalse(target.isSlideshowCard)
    }

    @Test
    fun resolve_restoresSlideshowLaunchCard() {
        val target = HomeFocusResolver.resolve(
            catalog = sampleCatalog,
            selection = HomeSelectionState(
                categoryId = "bottom_theme",
                sceneId = "b_img1",
                isSlideshowCard = true
            )
        )

        assertEquals(1, target.categoryIndex)
        assertEquals(1, target.rowItemIndex)
        assertEquals("b_img1", target.scene?.id)
        assertTrue(target.isSlideshowCard)
    }

    @Test
    fun resolve_fallsBackToFirstThemeWhenSelectionMissing() {
        val target = HomeFocusResolver.resolve(
            catalog = sampleCatalog,
            selection = HomeSelectionState(
                categoryId = "hidden_seasonal",
                sceneId = "x1",
                isSlideshowCard = false
            )
        )

        assertEquals(0, target.categoryIndex)
        assertEquals(0, target.rowItemIndex)
        assertEquals("t1", target.scene?.id)
        assertTrue(target.isSlideshowCard)
    }

    @Test
    fun resolve_jumpsToCategoryFirstCardWhenSceneIdIsNull() {
        val target = HomeFocusResolver.resolve(
            catalog = sampleCatalog,
            selection = HomeSelectionState(
                categoryId = "bottom_theme",
                sceneId = null,
                isSlideshowCard = false
            )
        )

        assertEquals(1, target.categoryIndex)
        assertEquals(0, target.rowItemIndex)
        assertEquals("b_vid", target.scene?.id)
        assertFalse(target.isSlideshowCard)
    }
}
