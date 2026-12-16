package com.faysoft.tvambience.data.repository

import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType

object SlideshowNavigator {

    fun imageScenesInCategory(catalog: AmbienceCatalog, categoryId: String): List<SceneItem> =
        catalog.categories
            .firstOrNull { it.id == categoryId }
            ?.scenes
            ?.filter { it.visualType == VisualType.IMAGE }
            .orEmpty()

    fun firstImageInCategory(catalog: AmbienceCatalog, categoryId: String): SceneItem? =
        imageScenesInCategory(catalog, categoryId).firstOrNull()

    fun nextImageInCategory(catalog: AmbienceCatalog, currentScene: SceneItem): SceneItem? =
        stepImageInCategory(catalog, currentScene, step = 1)

    fun previousImageInCategory(catalog: AmbienceCatalog, currentScene: SceneItem): SceneItem? =
        stepImageInCategory(catalog, currentScene, step = -1)

    fun imagePositionInCategory(catalog: AmbienceCatalog, scene: SceneItem): Pair<Int, Int> {
        val images = imageScenesInCategory(catalog, scene.categoryId)
        if (images.isEmpty()) return 0 to 0
        val idx = images.indexOfFirst { it.id == scene.id }
        return if (idx >= 0) (idx + 1) to images.size else 0 to images.size
    }

    private fun stepImageInCategory(
        catalog: AmbienceCatalog,
        currentScene: SceneItem,
        step: Int
    ): SceneItem? {
        val images = imageScenesInCategory(catalog, currentScene.categoryId)
        if (images.isEmpty()) return null
        val idx = images.indexOfFirst { it.id == currentScene.id }
        if (idx < 0) return images.first()
        val size = images.size
        val targetIdx = ((idx + step) % size + size) % size
        return images[targetIdx]
    }
}
