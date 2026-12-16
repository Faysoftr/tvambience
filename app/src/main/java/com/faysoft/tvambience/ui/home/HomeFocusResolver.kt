package com.faysoft.tvambience.ui.home

import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType

data class HomeSelectionState(
    val categoryId: String? = null,
    val sceneId: String? = null,
    val isSlideshowCard: Boolean = false
)

data class HomeFocusTarget(
    val categoryIndex: Int,
    val rowItemIndex: Int,
    val scene: SceneItem?,
    val isSlideshowCard: Boolean
)

/**
 * Resolves the LazyColumn category row and LazyRow card index on HomeScreen so returning
 * from a scene restores focus to the last selected theme and card.
 */
object HomeFocusResolver {

    fun resolve(catalog: AmbienceCatalog, selection: HomeSelectionState): HomeFocusTarget {
        val categories = catalog.categories
        if (categories.isEmpty()) {
            return HomeFocusTarget(
                categoryIndex = 0,
                rowItemIndex = 0,
                scene = null,
                isSlideshowCard = false
            )
        }

        val catIndex = selection.categoryId
            ?.let { targetId -> categories.indexOfFirst { it.id == targetId } }
            ?.takeIf { it >= 0 }
            ?: 0
        val category = categories[catIndex]

        val videoScenes = category.scenes.filter { it.visualType == VisualType.VIDEO }
        val imageScenes = category.scenes.filter { it.visualType == VisualType.IMAGE }
        val hasSlideshowCard = !category.id.startsWith("_") && imageScenes.size > 1
        val slideshowCardIndex = videoScenes.size

        if (selection.categoryId == category.id) {
            if (selection.isSlideshowCard && hasSlideshowCard) {
                return HomeFocusTarget(
                    categoryIndex = catIndex,
                    rowItemIndex = slideshowCardIndex,
                    scene = imageScenes.firstOrNull(),
                    isSlideshowCard = true
                )
            }

            if (selection.sceneId != null) {
                val videoIdx = videoScenes.indexOfFirst { it.id == selection.sceneId }
                if (videoIdx >= 0) {
                    return HomeFocusTarget(
                        categoryIndex = catIndex,
                        rowItemIndex = videoIdx,
                        scene = videoScenes[videoIdx],
                        isSlideshowCard = false
                    )
                }

                val imageIdx = imageScenes.indexOfFirst { it.id == selection.sceneId }
                if (imageIdx >= 0) {
                    val rowOffset = videoScenes.size + if (hasSlideshowCard) 1 else 0
                    return HomeFocusTarget(
                        categoryIndex = catIndex,
                        rowItemIndex = rowOffset + imageIdx,
                        scene = imageScenes[imageIdx],
                        isSlideshowCard = false
                    )
                }
            }
        }

        // Default within the resolved category: match CategoryRow's first focusable card
        val defaultScene = videoScenes.firstOrNull() ?: imageScenes.firstOrNull()
        val defaultIsSlideshow = videoScenes.isEmpty() && hasSlideshowCard
        return HomeFocusTarget(
            categoryIndex = catIndex,
            rowItemIndex = 0,
            scene = defaultScene,
            isSlideshowCard = defaultIsSlideshow
        )
    }
}
