package com.faysoft.tvambience.data.repository

import android.content.Context
import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.model.SceneItem

class CatalogRepository(private val context: Context) {

    @Volatile
    private var cachedRawCatalog: AmbienceCatalog? = null

    @Volatile
    private var cachedRemotePayload: RemoteCatalogPayload? = null

    @Volatile
    private var remoteMediaEnabled: Boolean = false

    @Volatile
    private var cachedLocalizedCatalog: AmbienceCatalog? = null

    @Volatile
    private var cachedLocalizedContext: Context = context

    @Volatile
    private var currentLangCode: String = "tr"

    fun getRawCatalog(): AmbienceCatalog {
        cachedRawCatalog?.let { return it }
        val json = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        return CatalogParser.parse(json).also { cachedRawCatalog = it }
    }

    fun updateLocalization(langCode: String, localizedContext: Context) {
        currentLangCode = langCode
        cachedLocalizedContext = localizedContext
        rebuildEffectiveCatalog()
    }

    fun updateRemoteCatalog(payload: RemoteCatalogPayload?, isOnline: Boolean) {
        cachedRemotePayload = payload
        remoteMediaEnabled = isOnline
        rebuildEffectiveCatalog()
    }

    private fun rebuildEffectiveCatalog() {
        val localizedLocal = CatalogLocalizer.localize(
            catalog = getRawCatalog(),
            langCode = currentLangCode,
            localizedContext = cachedLocalizedContext
        )
        val merged = RemoteCatalogMerger.merge(
            localCatalog = localizedLocal,
            remote = cachedRemotePayload,
            langCode = currentLangCode,
            includeRemoteMedia = remoteMediaEnabled
        )
        cachedLocalizedCatalog = CatalogLocalizer.localizeAudioLabelsAndTracks(
            catalog = merged,
            langCode = currentLangCode,
            localizedContext = cachedLocalizedContext
        )
    }

    fun getCatalog(): AmbienceCatalog =
        SeasonalVisibilityFilter.filterVisibleToday(cachedLocalizedCatalog ?: getRawCatalog())

    fun getCategoryById(categoryId: String): AmbienceCategory? =
        getCatalog().categories.firstOrNull { it.id == categoryId }

    fun getSceneById(sceneId: String): SceneItem? =
        getCatalog().categories.asSequence().flatMap { it.scenes.asSequence() }
            .firstOrNull { it.id == sceneId }

    fun getNextScene(currentSceneId: String): SceneItem? = cycleInCategory(currentSceneId, step = 1)

    fun getPreviousScene(currentSceneId: String): SceneItem? = cycleInCategory(currentSceneId, step = -1)

    fun getFirstImageInCategory(categoryId: String): SceneItem? =
        SlideshowNavigator.firstImageInCategory(getCatalog(), categoryId)

    fun getNextImageSceneInCategory(currentScene: SceneItem): SceneItem? =
        SlideshowNavigator.nextImageInCategory(getCatalog(), currentScene)

    fun getPreviousImageSceneInCategory(currentScene: SceneItem): SceneItem? =
        SlideshowNavigator.previousImageInCategory(getCatalog(), currentScene)

    fun getImagePositionInCategory(scene: SceneItem): Pair<Int, Int> =
        SlideshowNavigator.imagePositionInCategory(getCatalog(), scene)

    private fun cycleInCategory(currentSceneId: String, step: Int): SceneItem? {
        val categories = getCatalog().categories
        for (category in categories) {
            val idx = category.scenes.indexOfFirst { it.id == currentSceneId }
            if (idx >= 0 && category.scenes.isNotEmpty()) {
                val size = category.scenes.size
                val nextIdx = ((idx + step) % size + size) % size
                return category.scenes[nextIdx]
            }
        }
        return categories.firstOrNull()?.scenes?.firstOrNull()
    }
}
