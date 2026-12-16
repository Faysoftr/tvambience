package com.faysoft.tvambience

import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.repository.CatalogParser
import com.faysoft.tvambience.data.repository.SeasonalVisibilityFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SeasonalVisibilityTest {

    private fun christmasCategory() = AmbienceCategory(
        id = "christmas",
        title = "Yılbaşı & Noel",
        subtitle = "Sezonluk tema",
        iconKey = "CHRISTMAS",
        accentHex = "#E63946",
        visibleFromMonthDay = "11-15",
        visibleUntilMonthDay = "01-02",
        scenes = emptyList()
    )

    @Test
    fun christmasWindow_isVisibleFromNov15ThroughJan2() {
        val cat = christmasCategory()
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(cat, 11, 15))
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(cat, 12, 16))
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(cat, 12, 25))
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(cat, 12, 31))
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(cat, 1, 1))
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(cat, 1, 2))
    }

    @Test
    fun christmasWindow_automaticallyHidesAfterNewYear() {
        val cat = christmasCategory()
        assertFalse(SeasonalVisibilityFilter.isVisibleOn(cat, 1, 3))
        assertFalse(SeasonalVisibilityFilter.isVisibleOn(cat, 1, 15))
        assertFalse(SeasonalVisibilityFilter.isVisibleOn(cat, 3, 1))
        assertFalse(SeasonalVisibilityFilter.isVisibleOn(cat, 7, 4))
        assertFalse(SeasonalVisibilityFilter.isVisibleOn(cat, 11, 14))
    }

    @Test
    fun sameYearWindowAndUnconditionalCategory_behaveCorrectly() {
        val summerOnly = christmasCategory().copy(
            id = "summer_only",
            visibleFromMonthDay = "06-01",
            visibleUntilMonthDay = "08-31"
        )
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(summerOnly, 6, 1))
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(summerOnly, 7, 15))
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(summerOnly, 8, 31))
        assertFalse(SeasonalVisibilityFilter.isVisibleOn(summerOnly, 5, 31))
        assertFalse(SeasonalVisibilityFilter.isVisibleOn(summerOnly, 9, 1))

        val alwaysVisible = christmasCategory().copy(
            id = "always",
            visibleFromMonthDay = null,
            visibleUntilMonthDay = null
        )
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(alwaysVisible, 1, 3))
        assertTrue(SeasonalVisibilityFilter.isVisibleOn(alwaysVisible, 7, 1))
    }

    @Test
    fun catalogFilter_includesChristmasInDecemberAndHidesOnJan3() {
        val file = File("src/main/assets/catalog.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/catalog.json")
        val catalog = CatalogParser.parse(file.readText(Charsets.UTF_8))

        val december = SeasonalVisibilityFilter.filterVisible(catalog, 12, 16)
        assertEquals(13, december.categories.size)
        assertTrue(december.categories.any { it.id == "christmas" })

        val jan3 = SeasonalVisibilityFilter.filterVisible(catalog, 1, 3)
        assertEquals(12, jan3.categories.size)
        assertFalse(jan3.categories.any { it.id == "christmas" })
    }
}
