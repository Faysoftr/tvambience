package com.faysoft.tvambience

import com.faysoft.tvambience.data.preferences.AppLanguage
import com.faysoft.tvambience.data.repository.CatalogLocalizer
import com.faysoft.tvambience.data.repository.CatalogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LocalizationTest {

    private fun resolveAppMainDir(): File {
        val direct = File("src/main")
        if (direct.exists()) return direct
        val fromRoot = File("app/src/main")
        if (fromRoot.exists()) return fromRoot
        error("Could not locate app/src/main from ${File(".").absolutePath}")
    }

    private fun parseStringsXml(file: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val map = LinkedHashMap<String, String>()
        for (i in 0 until nodes.length) {
            val elem = nodes.item(i) as? Element ?: continue
            val name = elem.getAttribute("name")
            if (name.isNotBlank()) {
                map[name] = elem.textContent.orEmpty()
            }
        }
        return map
    }

    private fun extractFormatArgs(value: String): List<String> =
        Regex("%(?:\\d+\\$)?[ds]").findAll(value.replace("%%", ""))
            .map { it.value }
            .sorted()
            .toList()

    @Test
    fun resolveEffectiveCode_honorsExplicitLanguageAndSystemLocalesAndFallbacks() {
        assertEquals("de", AppLanguage.resolveEffectiveCode("de", "tr"))
        assertEquals("ja", AppLanguage.resolveEffectiveCode("JA", "en"))
        assertEquals("ar", AppLanguage.resolveEffectiveCode("ar", "es"))
        assertEquals("tr", AppLanguage.resolveEffectiveCode("", "tr_TR"))
        assertEquals("es", AppLanguage.resolveEffectiveCode(null, "es-MX"))
        assertEquals("zh", AppLanguage.resolveEffectiveCode("", "zh_CN"))
        assertEquals("pt", AppLanguage.resolveEffectiveCode("", "pt-BR"))
        assertEquals("hi", AppLanguage.resolveEffectiveCode("", "hi_IN"))
        assertEquals("ru", AppLanguage.resolveEffectiveCode("", "ru"))
        assertEquals("fr", AppLanguage.resolveEffectiveCode("", "fr_CA"))
        assertEquals("en", AppLanguage.resolveEffectiveCode("", "pl_PL"))
        assertEquals("en", AppLanguage.resolveEffectiveCode("unknown", "sv"))
    }

    @Test
    fun stepLanguage_wrapsCleanlyAndChecksRtl() {
        assertEquals(AppLanguage.TURKISH, AppLanguage.step(AppLanguage.SYSTEM, 1))
        assertEquals(AppLanguage.JAPANESE, AppLanguage.step(AppLanguage.SYSTEM, -1))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.step(AppLanguage.JAPANESE, 1))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.step(AppLanguage.TURKISH, 1))

        assertTrue(AppLanguage.isRtl("ar"))
        assertTrue(AppLanguage.isRtl("AR"))
        assertFalse(AppLanguage.isRtl("tr"))
        assertFalse(AppLanguage.isRtl("en"))
    }

    @Test
    fun allStringsXmlFiles_haveMatchingKeysAndPlaceholders() {
        val mainDir = resolveAppMainDir()
        val resDir = File(mainDir, "res")
        val baseFile = File(resDir, "values/strings.xml")
        assertTrue("Missing base strings.xml", baseFile.exists())
        val baseStrings = parseStringsXml(baseFile)
        assertTrue(baseStrings.isNotEmpty())

        val qualifiers = listOf(
            "values-tr", "values-es", "values-zh", "values-hi", "values-ar",
            "values-fr", "values-pt", "values-ru", "values-de", "values-ja"
        )
        for (qualifier in qualifiers) {
            val file = File(resDir, "$qualifier/strings.xml")
            assertTrue("Missing $qualifier/strings.xml", file.exists())
            val localized = parseStringsXml(file)
            assertEquals("Key mismatch in $qualifier", baseStrings.keys, localized.keys)

            for ((key, baseVal) in baseStrings) {
                val locVal = localized.getValue(key)
                assertTrue("Blank string $key in $qualifier", locVal.isNotBlank())
                assertEquals(
                    "Placeholder mismatch for $key in $qualifier",
                    extractFormatArgs(baseVal),
                    extractFormatArgs(locVal)
                )
            }
        }
    }

    @Test
    fun allSceneTranslations_coverEveryCatalogScene() {
        val mainDir = resolveAppMainDir()
        val assetsDir = File(mainDir, "assets")
        val catalog = CatalogParser.parse(File(assetsDir, "catalog.json").readText(Charsets.UTF_8))
        val expectedSceneIds = catalog.categories.flatMap { it.scenes }.map { it.id }.toSet()
        assertTrue(expectedSceneIds.size >= 207)

        val sceneLanguages = listOf("en", "es", "zh", "hi", "ar", "fr", "pt", "ru", "de", "ja")
        for (lang in sceneLanguages) {
            val file = File(assetsDir, "i18n/scenes_$lang.json")
            assertTrue("Missing ${file.name}", file.exists())
            val map = CatalogLocalizer.parseSceneTranslations(file.readText(Charsets.UTF_8))
            assertEquals("Scene ID mismatch in ${file.name}", expectedSceneIds, map.keys)
            for ((sceneId, pair) in map) {
                assertTrue("Blank title for $sceneId in $lang", pair.first.isNotBlank())
                assertTrue("Blank subtitle for $sceneId in $lang", pair.second.isNotBlank())
            }
        }
    }
}
