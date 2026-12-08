// Guide page: purchase/query-products.md
package com.onestorecorp.onesdk.quickstart

import com.onestorecorp.onesdk.OneSdk
import com.onestorecorp.onesdk.purchase.api.ProductDetails
import com.onestorecorp.onesdk.purchase.api.PurchaseStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The products the store returned, drawn by the Purchase screen.
 *
 * Immutable; thread-safe.
 *
 * @property loading `true` while a query is running.
 * @property details product details by product ID. A product the store does not sell, or a type this store does not have, is missing.
 * @property errorCode the error code of the last failed query, or `null`.
 */
data class ProductsState(
    val loading: Boolean = false,
    val details: Map<String, ProductDetails> = emptyMap(),
    val errorCode: String? = null,
)

/**
 * Looks up the products of [Products] in the store, to show their names and prices.
 *
 * The Purchase screen calls [load] when it opens and draws [state]. The app never makes its own names or prices:
 * it shows `ProductDetails.title()` and `formattedPrice()` as the store returns them, in the store's currency.
 *
 * One per app. Not thread-safe; call it on the main thread only (SDK callbacks also arrive on the main thread).
 */
object ProductQuery {
    private val _state = MutableStateFlow(ProductsState())

    /**
     * The products the Purchase screen draws.
     */
    val state: StateFlow<ProductsState> = _state.asStateFlow()

    /**
     * Queries every product type this sample sells, one call per type.
     */
    fun load() {
        val types = Products.typesForThisStore
        var waiting = types.size
        _state.update { it.copy(loading = true, errorCode = null) }
        for (type in types) {
            val ids = Products.forThisStore.filter { it.type == type }.map { it.productId }
            OneSdk.purchase.queryProductDetails(ids, type) { r ->
                waiting--
                _state.update { s ->
                    val updated = when (r.status()) {
                        // ids the store does not sell are left out of the list
                        PurchaseStatus.OK -> s.copy(details = s.details + r.productDetails().associateBy { it.productId() })
                        PurchaseStatus.FEATURE_NOT_SUPPORTED -> s   // the store does not have this type; its section is not shown
                        else -> s.copy(errorCode = r.errorCode())
                    }
                    updated.copy(loading = waiting > 0)
                }
            }
        }
    }

    /**
     * Queries the products if no query has run yet; for screens that show product names but do not sell (Purchases, Store extensions).
     */
    fun loadIfNeeded() {
        val s = _state.value
        if (s.details.isEmpty() && !s.loading) load()
    }

    /**
     * Returns the store's details of a product, or `null` if it was not returned.
     */
    fun details(productId: String): ProductDetails? = _state.value.details[productId]
}
