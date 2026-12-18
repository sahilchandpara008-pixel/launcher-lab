package com.reelhome.app.monetization

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.reelhome.app.BuildConfig
import com.reelhome.app.data.preferences.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface PremiumOffer {
    data object Loading : PremiumOffer
    /** The subscription isn't set up in Play Console yet (or Play is unavailable). */
    data class Unavailable(val reason: String) : PremiumOffer
    data class Available(val price: String, val period: String) : PremiumOffer
}

/**
 * Ad-free premium through Google Play Billing. The product id comes from
 * BuildConfig.PREMIUM_PRODUCT_ID and must exist as a subscription in Play Console.
 */
@Singleton
class PremiumRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: UserPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var productDetails: ProductDetails? = null

    private val _offer = MutableStateFlow<PremiumOffer>(PremiumOffer.Loading)
    val offer: StateFlow<PremiumOffer> = _offer.asStateFlow()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                scope.launch { handlePurchases(purchases) }
            }
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    /** Connects, restores any existing subscription, and loads the price. */
    fun refresh() {
        scope.launch {
            if (!connect()) {
                _offer.value = PremiumOffer.Unavailable("Google Play billing isn't available on this device.")
                return@launch
            }
            val purchases = client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
            )
            if (purchases.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases.purchasesList)
                val active = purchases.purchasesList.any {
                    it.purchaseState == Purchase.PurchaseState.PURCHASED && BuildConfig.PREMIUM_PRODUCT_ID in it.products
                }
                preferences.setPremium(active)
            }
            loadOffer()
        }
    }

    private suspend fun loadOffer() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(BuildConfig.PREMIUM_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                )
            ).build()
        val result = client.queryProductDetails(params)
        val details = result.productDetailsList?.firstOrNull()
        productDetails = details
        val phase = details?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.lastOrNull()
        _offer.value = if (details == null || phase == null) {
            PremiumOffer.Unavailable("Premium isn't available yet.")
        } else {
            PremiumOffer.Available(phase.formattedPrice, readablePeriod(phase.billingPeriod))
        }
    }

    fun purchase(activity: Activity): Boolean {
        val details = productDetails ?: return false
        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: return false
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(offerToken)
                        .build()
                )
            ).build()
        return client.launchBillingFlow(activity, params).responseCode == BillingClient.BillingResponseCode.OK
    }

    private suspend fun handlePurchases(purchases: List<Purchase>) {
        purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }.forEach { purchase ->
            if (!purchase.isAcknowledged) {
                client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                )
            }
            if (BuildConfig.PREMIUM_PRODUCT_ID in purchase.products) preferences.setPremium(true)
        }
    }

    private suspend fun connect(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) {
                        continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    if (continuation.isActive) continuation.resume(false)
                }
            })
        }
    }

    private fun readablePeriod(iso: String): String = when (iso) {
        "P1W" -> "week"
        "P1M" -> "month"
        "P3M" -> "3 months"
        "P6M" -> "6 months"
        "P1Y" -> "year"
        else -> iso
    }
}
