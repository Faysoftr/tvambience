package com.faysoft.tvambience

import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.repository.CatalogParser
import com.faysoft.tvambience.data.repository.SlideshowNavigator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SlideshowNavigatorTest {

    private fun loadCatalog() = CatalogParser.parse(
        (File("src/main/assets/catalog.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/catalog.json")).readText(Charsets.UTF_8)
    )

    @Test
    fun imageScenesInCategory_staysIsolatedPerCategory() {
        val catalog = loadCatalog()
        assertEquals(16, catalog.categories.size)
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
            "volcano"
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
}
