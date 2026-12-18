package com.faysoft.tvambience.data.repository

import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import kotlin.random.Random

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

    /**
     * Builds a randomized slideshow sequence over [images].
     * When [pinnedFirstId] is supplied, that scene opens the sequence and the rest are shuffled.
     * When [avoidFirstId] is supplied (and >1 scenes exist), ensures the opening slide differs from the last session.
     */
    fun buildShuffledImageOrder(
        images: List<SceneItem>,
        pinnedFirstId: String? = null,
        avoidFirstId: String? = null,
        random: Random = Random.Default
    ): List<SceneItem> {
        if (images.size <= 1) return images
        if (pinnedFirstId != null) {
            val pinned = images.firstOrNull { it.id == pinnedFirstId }
            if (pinned != null) {
                val rest = images.filterNot { it.id == pinnedFirstId }.shuffled(random)
                return listOf(pinned) + rest
            }
        }
        val shuffled = images.shuffled(random).toMutableList()
        if (avoidFirstId != null && shuffled.first().id == avoidFirstId) {
            val altIdx = shuffled.indexOfFirst { it.id != avoidFirstId }
            if (altIdx > 0) {
                val tmp = shuffled[0]
                shuffled[0] = shuffled[altIdx]
                shuffled[altIdx] = tmp
            }
        }
        return shuffled
    }

    fun nextInOrder(order: List<SceneItem>, currentSceneId: String): SceneItem? =
        stepInOrder(order, currentSceneId, step = 1)

    fun previousInOrder(order: List<SceneItem>, currentSceneId: String): SceneItem? =
        stepInOrder(order, currentSceneId, step = -1)

    fun positionInOrder(order: List<SceneItem>, currentSceneId: String): Pair<Int, Int> {
        if (order.isEmpty()) return 0 to 0
        val idx = order.indexOfFirst { it.id == currentSceneId }
        return if (idx >= 0) (idx + 1) to order.size else 0 to order.size
    }

    private fun stepInOrder(
        order: List<SceneItem>,
        currentSceneId: String,
        step: Int
    ): SceneItem? {
        if (order.isEmpty()) return null
        val idx = order.indexOfFirst { it.id == currentSceneId }
        if (idx < 0) return order.first()
        val size = order.size
        val targetIdx = ((idx + step) % size + size) % size
        return order[targetIdx]
    }
}
