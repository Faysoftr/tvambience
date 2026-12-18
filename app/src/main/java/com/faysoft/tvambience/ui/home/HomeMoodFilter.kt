package com.faysoft.tvambience.ui.home

import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.model.SceneItem

enum class HomeMood {
    ALL,
    COZY_LOUNGE,
    NATURE_SEASONS,
    ANIMALS,
    COSMOS_EPIC
}

object HomeCatalogOrganizer {

    const val FAVORITES_CATEGORY_ID = "_favorites"
    const val RECENTS_CATEGORY_ID = "_recents"

    private val cozyLoungeIds = setOf(
        "christmas",
        "warm_fire",
        "wine_lounge",
        "romantic",
        "dance_party"
    )

    private val natureSeasonsIds = setOf(
        "winter_snow",
        "sea_summer",
        "spring_nature",
        "landscapes",
        "sunset",
        "clouds",
        "mountains",
        "rain"
    )

    private val animalsIds = setOf(
        "cute_animals",
        "wild_predators",
        "birds_of_prey",
        "cute_birds"
    )

    private val cosmosEpicIds = setOf(
        "fantasy_realms",
        "space",
        "solar_system",
        "volcano"
    )

    private val eveningCategoryIds = setOf(
        "warm_fire",
        "wine_lounge",
        "romantic",
        "christmas",
        "space",
        "solar_system",
        "fantasy_realms",
        "sunset",
        "rain"
    )

    private val daytimeCategoryIds = setOf(
        "spring_nature",
        "sea_summer",
        "landscapes",
        "winter_snow",
        "cute_birds",
        "cute_animals",
        "clouds",
        "mountains"
    )

    fun moodForCategory(categoryId: String): HomeMood = when (categoryId) {
        in cozyLoungeIds -> HomeMood.COZY_LOUNGE
        in natureSeasonsIds -> HomeMood.NATURE_SEASONS
        in animalsIds -> HomeMood.ANIMALS
        in cosmosEpicIds -> HomeMood.COSMOS_EPIC
        else -> HomeMood.ALL
    }

    fun buildDisplayedCatalog(
        catalog: AmbienceCatalog,
        mood: HomeMood,
        favoriteIds: List<String>,
        recentIds: List<String>,
        favoritesTitle: String,
        recentsTitle: String
    ): AmbienceCatalog {
        if (mood != HomeMood.ALL) {
            val filtered = catalog.categories.filter { moodForCategory(it.id) == mood }
            return catalog.copy(categories = filtered.ifEmpty { catalog.categories })
        }

        val visibleScenesById = catalog.categories
            .asSequence()
            .flatMap { it.scenes.asSequence() }
            .associateBy { it.id }

        val result = mutableListOf<AmbienceCategory>()

        val favoriteScenes = favoriteIds.mapNotNull { visibleScenesById[it] }
        if (favoriteScenes.isNotEmpty()) {
            result += AmbienceCategory(
                id = FAVORITES_CATEGORY_ID,
                title = favoritesTitle,
                subtitle = "",
                iconKey = "ROMANTIC",
                accentHex = "#FF9A4A",
                scenes = favoriteScenes
            )
        }

        val recentScenes = recentIds.mapNotNull { visibleScenesById[it] }
        if (recentScenes.isNotEmpty()) {
            result += AmbienceCategory(
                id = RECENTS_CATEGORY_ID,
                title = recentsTitle,
                subtitle = "",
                iconKey = "CLOCK",
                accentHex = "#66C7B8",
                scenes = recentScenes
            )
        }

        result += catalog.categories
        return catalog.copy(categories = result)
    }

    fun pickSurpriseScene(
        catalog: AmbienceCatalog,
        excludeSceneId: String?,
        hourOfDay: Int,
        randomIndex: (Int) -> Int
    ): SceneItem? {
        val allScenes = catalog.categories.flatMap { it.scenes }
        if (allScenes.isEmpty()) return null

        val preferredCategoryIds = if (hourOfDay in 6..18) daytimeCategoryIds else eveningCategoryIds
        val preferred = catalog.categories
            .filter { it.id in preferredCategoryIds }
            .flatMap { it.scenes }
            .filter { it.id != excludeSceneId }

        val pool = when {
            preferred.isNotEmpty() -> preferred
            else -> allScenes.filter { it.id != excludeSceneId }.ifEmpty { allScenes }
        }

        val idx = randomIndex(pool.size).coerceIn(0, pool.lastIndex)
        return pool[idx]
    }
}
