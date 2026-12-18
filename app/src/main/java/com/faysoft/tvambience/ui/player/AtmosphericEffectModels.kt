package com.faysoft.tvambience.ui.player

enum class AtmosphericVisualEffect {
    SNOW,
    EMBERS,
    RAIN,
    PETALS,
    LEAVES,
    HEARTS,
    SUNLIGHT_MIST,
    DUST_WIND,
    FIREFLIES,
    STARLIGHT
}

enum class AtmosphericEffectMode {
    AUTO,
    OFF,
    SNOW,
    EMBERS,
    RAIN,
    PETALS,
    LEAVES,
    HEARTS,
    SUNLIGHT_MIST,
    DUST_WIND,
    FIREFLIES,
    STARLIGHT
}

object AtmosphericEffectResolver {

    fun defaultEffectForTheme(
        categoryId: String,
        iconKey: String = ""
    ): AtmosphericVisualEffect = when (categoryId.lowercase()) {
        "christmas", "winter_snow" -> AtmosphericVisualEffect.SNOW
        "warm_fire", "volcano" -> AtmosphericVisualEffect.EMBERS
        "rain", "wine_lounge" -> AtmosphericVisualEffect.RAIN
        "spring_nature" -> AtmosphericVisualEffect.LEAVES
        "cute_birds" -> AtmosphericVisualEffect.PETALS
        "sea_summer", "landscapes", "cute_animals", "birds_of_prey",
        "sunset", "clouds", "mountains" -> AtmosphericVisualEffect.SUNLIGHT_MIST
        "wild_predators" -> AtmosphericVisualEffect.DUST_WIND
        "romantic" -> AtmosphericVisualEffect.HEARTS
        "fantasy_realms" -> AtmosphericVisualEffect.FIREFLIES
        "space", "solar_system", "dance_party" -> AtmosphericVisualEffect.STARLIGHT
        else -> when (iconKey.uppercase()) {
            "WINTER", "CHRISTMAS" -> AtmosphericVisualEffect.SNOW
            "FIREPLACE", "VOLCANO" -> AtmosphericVisualEffect.EMBERS
            "RAIN", "WINE" -> AtmosphericVisualEffect.RAIN
            "NATURE" -> AtmosphericVisualEffect.LEAVES
            "SONGBIRD" -> AtmosphericVisualEffect.PETALS
            "ROMANTIC" -> AtmosphericVisualEffect.HEARTS
            "FANTASY" -> AtmosphericVisualEffect.FIREFLIES
            "SPACE", "SOLAR_SYSTEM", "DANCE" -> AtmosphericVisualEffect.STARLIGHT
            "PREDATOR" -> AtmosphericVisualEffect.DUST_WIND
            else -> AtmosphericVisualEffect.SUNLIGHT_MIST
        }
    }

    fun resolveVisualEffect(
        mode: AtmosphericEffectMode,
        categoryId: String,
        iconKey: String = ""
    ): AtmosphericVisualEffect? = when (mode) {
        AtmosphericEffectMode.OFF -> null
        AtmosphericEffectMode.AUTO -> defaultEffectForTheme(categoryId, iconKey)
        AtmosphericEffectMode.SNOW -> AtmosphericVisualEffect.SNOW
        AtmosphericEffectMode.EMBERS -> AtmosphericVisualEffect.EMBERS
        AtmosphericEffectMode.RAIN -> AtmosphericVisualEffect.RAIN
        AtmosphericEffectMode.PETALS -> AtmosphericVisualEffect.PETALS
        AtmosphericEffectMode.LEAVES -> AtmosphericVisualEffect.LEAVES
        AtmosphericEffectMode.HEARTS -> AtmosphericVisualEffect.HEARTS
        AtmosphericEffectMode.SUNLIGHT_MIST -> AtmosphericVisualEffect.SUNLIGHT_MIST
        AtmosphericEffectMode.DUST_WIND -> AtmosphericVisualEffect.DUST_WIND
        AtmosphericEffectMode.FIREFLIES -> AtmosphericVisualEffect.FIREFLIES
        AtmosphericEffectMode.STARLIGHT -> AtmosphericVisualEffect.STARLIGHT
    }

    fun toggleQuick(current: AtmosphericEffectMode): AtmosphericEffectMode =
        if (current == AtmosphericEffectMode.OFF) {
            AtmosphericEffectMode.AUTO
        } else {
            AtmosphericEffectMode.OFF
        }

    fun nextMode(current: AtmosphericEffectMode): AtmosphericEffectMode {
        val all = AtmosphericEffectMode.entries
        val idx = all.indexOf(current).coerceAtLeast(0)
        return all[(idx + 1) % all.size]
    }
}
