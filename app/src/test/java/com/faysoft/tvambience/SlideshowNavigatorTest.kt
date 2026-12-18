package com.faysoft.tvambience

import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.repository.CatalogParser
import com.faysoft.tvambience.data.repository.SlideshowNavigator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class SlideshowNavigatorTest {

    private fun loadCatalog() = CatalogParser.parse(
        (File("src/main/assets/catalog.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/catalog.json")).readText(Charsets.UTF_8)
    )

    @Test
    fun imageScenesInCategory_staysIsolatedPerCategory() {
        val catalog = loadCatalog()
        assertEquals(21, catalog.categories.size)
        for (cat in catalog.categories) {
            val images = SlideshowNavigator.imageScenesInCategory(catalog, cat.id)
            assertTrue(images.isNotEmpty())
            assertTrue(images.all { it.visualType == VisualType.IMAGE && it.categoryId == cat.id })
        }
    }

    @Test
    fun nextAndPreviousImage_wrapStrictlyInsideMultiImageCategories() {
        val catalog = loadCatalog()
        for (categoryId in listOf(
            "christmas",
            "fantasy_realms",
            "cute_animals",
            "wild_predators",
            "birds_of_prey",
            "cute_birds",
            "landscapes",
            "space",
            "solar_system",
            "volcano",
            "sunset",
            "clouds",
            "mountains",
            "rain"
        )) {
            val images = SlideshowNavigator.imageScenesInCategory(catalog, categoryId)
            assertTrue("$categoryId must have >= 3 images", images.size >= 3)
            val first = images.first()
            val last = images.last()

            val wrappedNext = SlideshowNavigator.nextImageInCategory(catalog, last)
            assertNotNull(wrappedNext)
            assertEquals(first.id, wrappedNext?.id)
            assertEquals(categoryId, wrappedNext?.categoryId)

            val wrappedPrev = SlideshowNavigator.previousImageInCategory(catalog, first)
            assertNotNull(wrappedPrev)
            assertEquals(last.id, wrappedPrev?.id)
            assertEquals(categoryId, wrappedPrev?.categoryId)
        }
    }

    @Test
    fun imagePositionInCategory_reportsOneBasedIndexAndTotal() {
        val catalog = loadCatalog()
        val christmasImages = SlideshowNavigator.imageScenesInCategory(catalog, "christmas")
        val total = christmasImages.size
        assertTrue(total >= 6)
        assertEquals(1 to total, SlideshowNavigator.imagePositionInCategory(catalog, christmasImages.first()))
        assertEquals(3 to total, SlideshowNavigator.imagePositionInCategory(catalog, christmasImages[2]))
        assertEquals(total to total, SlideshowNavigator.imagePositionInCategory(catalog, christmasImages.last()))
    }

    @Test
    fun buildShuffledImageOrder_preservesAllScenesHonorsPinnedAndAvoidsLastOpening() {
        val catalog = loadCatalog()
        val images = SlideshowNavigator.imageScenesInCategory(catalog, "sunset")
        assertTrue(images.size >= 10)

        val avoidedFirst = images.first().id
        val shuffled = SlideshowNavigator.buildShuffledImageOrder(
            images = images,
            avoidFirstId = avoidedFirst,
            random = Random(42)
        )
        assertEquals(images.map { it.id }.toSet(), shuffled.map { it.id }.toSet())
        assertEquals(images.size, shuffled.size)
        assertNotEquals(avoidedFirst, shuffled.first().id)

        val pinnedTarget = images[4].id
        val pinnedOrder = SlideshowNavigator.buildShuffledImageOrder(
            images = images,
            pinnedFirstId = pinnedTarget,
            random = Random(7)
        )
        assertEquals(pinnedTarget, pinnedOrder.first().id)
        assertEquals(images.map { it.id }.toSet(), pinnedOrder.map { it.id }.toSet())

        val first = pinnedOrder.first()
        val last = pinnedOrder.last()
        assertEquals(first.id, SlideshowNavigator.nextInOrder(pinnedOrder, last.id)?.id)
        assertEquals(last.id, SlideshowNavigator.previousInOrder(pinnedOrder, first.id)?.id)
        assertEquals(1 to pinnedOrder.size, SlideshowNavigator.positionInOrder(pinnedOrder, first.id))
        assertEquals(pinnedOrder.size to pinnedOrder.size, SlideshowNavigator.positionInOrder(pinnedOrder, last.id))
    }
}
