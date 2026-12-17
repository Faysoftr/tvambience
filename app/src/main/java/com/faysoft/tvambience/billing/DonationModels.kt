package com.faysoft.tvambience.billing

enum class DonationTier(
    val productId: String,
    val fallbackPriceUsd: String,
    val isPopular: Boolean
) {
    COFFEE("tv_ambience_tip_small", "$2.99", false),
    WARM_SUPPORT("tv_ambience_tip_medium", "$7.99", true),
    PATRON("tv_ambience_tip_large", "$19.99", false)
}

enum class DonationStatus {
    IDLE,
    CONNECTING,
    READY,
    PURCHASING,
    PENDING,
    THANK_YOU,
    STORE_UNAVAILABLE,
    CANCELLED,
    ERROR
}

data class DonationTierDisplay(
    val tier: DonationTier,
    val formattedPrice: String,
    val isStorePriceLoaded: Boolean
)

data class DonationUiState(
    val status: DonationStatus = DonationStatus.IDLE,
    val tiers: List<DonationTierDisplay> = DonationHelper.defaultTiers(),
    val lastDonatedTier: DonationTier? = null,
    val totalDonationsCount: Int = 0
) {
    val isSupporter: Boolean
        get() = totalDonationsCount > 0
}

object DonationHelper {

    fun productIds(): List<String> = DonationTier.entries.map { it.productId }

    fun defaultTiers(): List<DonationTierDisplay> = DonationTier.entries.map { tier ->
        DonationTierDisplay(
            tier = tier,
            formattedPrice = tier.fallbackPriceUsd,
            isStorePriceLoaded = false
        )
    }

    fun mergeStorePrices(storePricesByProductId: Map<String, String>): List<DonationTierDisplay> =
        DonationTier.entries.map { tier ->
            val storePrice = storePricesByProductId[tier.productId]?.trim()?.takeIf { it.isNotEmpty() }
            if (storePrice != null) {
                DonationTierDisplay(
                    tier = tier,
                    formattedPrice = storePrice,
                    isStorePriceLoaded = true
                )
            } else {
                DonationTierDisplay(
                    tier = tier,
                    formattedPrice = tier.fallbackPriceUsd,
                    isStorePriceLoaded = false
                )
            }
        }

    fun tierForProductId(productId: String): DonationTier? =
        DonationTier.entries.firstOrNull { it.productId == productId }
}
