package com.faysoft.tvambience.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

class DonationBillingManager(
    context: Context,
    initialDonationCount: Int,
    private val onDonationCompleted: (DonationTier) -> Unit
) {
    private val appContext = context.applicationContext
    private val productDetailsById = ConcurrentHashMap<String, ProductDetails>()
    private val consumedTokens = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var isConnecting = false

    @Volatile
    private var isDestroyed = false

    private val _uiState = MutableStateFlow(
        DonationUiState(totalDonationsCount = initialDonationCount.coerceAtLeast(0))
    )
    val uiState: StateFlow<DonationUiState> = _uiState.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases.isNullOrEmpty()) {
                    resetTransientStatus()
                } else {
                    purchases.forEach { handlePurchase(it) }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update { it.copy(status = DonationStatus.CANCELLED) }
            }

            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
            BillingClient.BillingResponseCode.SERVICE_DISCONNECTED -> {
                _uiState.update { it.copy(status = DonationStatus.STORE_UNAVAILABLE) }
            }

            else -> {
                _uiState.update { it.copy(status = DonationStatus.ERROR) }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun connectAndLoadProducts() {
        if (isDestroyed) return

        if (billingClient.isReady) {
            if (productDetailsById.isNotEmpty()) {
                _uiState.update { current ->
                    val nextStatus = when (current.status) {
                        DonationStatus.THANK_YOU,
                        DonationStatus.PENDING,
                        DonationStatus.PURCHASING -> current.status
                        else -> DonationStatus.READY
                    }
                    current.copy(status = nextStatus)
                }
                queryUnconsumedPurchases()
            } else {
                queryDonationProducts()
            }
            return
        }

        if (isConnecting) return
        isConnecting = true
        _uiState.update { it.copy(status = DonationStatus.CONNECTING) }

        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    isConnecting = false
                    if (isDestroyed) return
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        queryDonationProducts()
                        queryUnconsumedPurchases()
                    } else {
                        _uiState.update { it.copy(status = DonationStatus.STORE_UNAVAILABLE) }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isConnecting = false
                }
            })
        }.onFailure {
            isConnecting = false
            _uiState.update { it.copy(status = DonationStatus.STORE_UNAVAILABLE) }
        }
    }

    private fun queryDonationProducts() {
        val productList = DonationHelper.productIds().map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (isDestroyed) return@queryProductDetailsAsync
            val productDetailsList = queryProductDetailsResult.productDetailsList
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK &&
                productDetailsList.isNotEmpty()
            ) {
                val priceMap = LinkedHashMap<String, String>()
                productDetailsList.forEach { details ->
                    productDetailsById[details.productId] = details
                    val primaryOffer = details.oneTimePurchaseOfferDetails
                        ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull()
                    val formatted = primaryOffer?.formattedPrice
                    if (!formatted.isNullOrBlank()) {
                        priceMap[details.productId] = formatted
                    }
                }
                _uiState.update { current ->
                    current.copy(
                        status = if (current.status == DonationStatus.THANK_YOU) {
                            DonationStatus.THANK_YOU
                        } else {
                            DonationStatus.READY
                        },
                        tiers = DonationHelper.mergeStorePrices(priceMap)
                    )
                }
            } else {
                _uiState.update { current ->
                    current.copy(
                        status = DonationStatus.STORE_UNAVAILABLE,
                        tiers = DonationHelper.defaultTiers()
                    )
                }
            }
        }
    }

    private fun queryUnconsumedPurchases() {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (isDestroyed) return@queryPurchasesAsync
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handlePurchase(it) }
            }
        }
    }

    fun launchPurchase(activity: Activity, tier: DonationTier) {
        if (isDestroyed) return
        val details = productDetailsById[tier.productId]
        if (!billingClient.isReady || details == null) {
            _uiState.update { it.copy(status = DonationStatus.STORE_UNAVAILABLE) }
            if (!billingClient.isReady) {
                connectAndLoadProducts()
            }
            return
        }

        _uiState.update { it.copy(status = DonationStatus.PURCHASING) }

        val offerToken = (details.oneTimePurchaseOfferDetails
            ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull())?.offerToken
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (!offerToken.isNullOrBlank()) {
            productParamsBuilder.setOfferToken(offerToken)
        }
        val productParams = productParamsBuilder.build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            val fallbackStatus = when (result.responseCode) {
                BillingClient.BillingResponseCode.USER_CANCELED -> DonationStatus.CANCELLED
                BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
                BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> DonationStatus.STORE_UNAVAILABLE
                else -> DonationStatus.ERROR
            }
            _uiState.update { it.copy(status = fallbackStatus) }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> consumeDonationPurchase(purchase)
            Purchase.PurchaseState.PENDING -> {
                _uiState.update { it.copy(status = DonationStatus.PENDING) }
            }
            else -> Unit
        }
    }

    private fun consumeDonationPurchase(purchase: Purchase) {
        val token = purchase.purchaseToken
        if (!consumedTokens.add(token)) return

        val tier = purchase.products
            .asSequence()
            .mapNotNull { DonationHelper.tierForProductId(it) }
            .firstOrNull()
            ?: DonationTier.WARM_SUPPORT

        val consumeParams = ConsumeParams.newBuilder()
            .setPurchaseToken(token)
            .build()

        billingClient.consumeAsync(consumeParams) { billingResult, _ ->
            if (isDestroyed) return@consumeAsync
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                onDonationCompleted(tier)
                _uiState.update { current ->
                    current.copy(
                        status = DonationStatus.THANK_YOU,
                        lastDonatedTier = tier,
                        totalDonationsCount = current.totalDonationsCount + 1
                    )
                }
            } else {
                consumedTokens.remove(token)
                _uiState.update { it.copy(status = DonationStatus.ERROR) }
            }
        }
    }

    fun updateDonationCount(count: Int) {
        _uiState.update { it.copy(totalDonationsCount = count.coerceAtLeast(0)) }
    }

    fun resetTransientStatus() {
        _uiState.update { current ->
            val settledStatus = if (productDetailsById.isNotEmpty()) {
                DonationStatus.READY
            } else {
                DonationStatus.IDLE
            }
            current.copy(status = settledStatus)
        }
    }

    fun destroy() {
        isDestroyed = true
        runCatching { billingClient.endConnection() }
    }
}
