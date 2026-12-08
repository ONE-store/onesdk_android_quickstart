// Guide page: purchase/pending-purchases.md (finishing unconfirmed purchases and restoring purchases)
package com.onestorecorp.onesdk.quickstart

import com.onestorecorp.onesdk.OneSdk
import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.purchase.api.PurchaseData
import com.onestorecorp.onesdk.purchase.api.PurchaseState
import com.onestorecorp.onesdk.purchase.api.PurchaseStatus
import com.onestorecorp.onesdk.purchase.api.PurchasesResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * What the Purchases screen draws.
 *
 * Immutable; thread-safe.
 *
 * @property loading `true` while [PurchaseRestore.load] is running.
 * @property purchases the purchases the store returned, of the products this sample sells; `null` before the first load.
 * @property errorCode the error code of a failed query, or `null`.
 */
data class RestoreState(
    val loading: Boolean = false,
    val purchases: List<PurchaseData>? = null,
    val errorCode: String? = null,
) {
    /**
     * How many purchases still need `consume` or `acknowledge`; the store refunds them after 3 days.
     */
    val unfinishedCount: Int
        get() = purchases.orEmpty().count(PurchaseRestore::needsConfirm)
}

/**
 * The result of one `consume` or `acknowledge` from the Purchases screen, shown in a snackbar.
 *
 * Immutable; thread-safe.
 *
 * @property call `consume` or `acknowledge`.
 * @property errorCode the error code if it failed, or `null` if it succeeded.
 */
data class ConfirmResult(val productId: String, val call: String, val status: PurchaseStatus, val errorCode: String?)

/**
 * Reads the purchases the user owns, and finishes the ones not yet consumed or acknowledged; also receives purchases completed outside a purchase call.
 *
 * - The Purchases screen calls [load] when it opens and on pull to refresh, calls [confirm], and draws [state].
 * - [QuickstartApplication] passes [onPurchasesUpdated] to `configure` as the purchase update listener.
 *
 * `queryPurchases` returns, per product type:
 * - purchases not yet consumed or acknowledged (paid, or pending payment);
 * - coin packs acknowledged but not consumed yet;
 * - active subscriptions and the monthly pass.
 * That is also the "restore purchases" of ONE store and Google Play, which keep purchases on their servers.
 *
 * In this sample every purchase is finished here: the Purchase screen only buys, so its purchases show up in this list.
 * [confirm] hands a purchase to [PurchaseFlow.handle], which consumes or acknowledges it.
 * Your app runs the same query when it starts, and finishes purchases without the user asking.
 *
 * One per app. Not thread-safe; call it on the main thread only (SDK callbacks also arrive on the main thread).
 */
object PurchaseRestore {
    private val _state = MutableStateFlow(RestoreState())
    private val _results = MutableSharedFlow<ConfirmResult>(extraBufferCapacity = 8)

    /**
     * The result of each [confirm], for the Purchases screen's snackbar. Results produced while no screen is subscribed are not kept.
     */
    val results: SharedFlow<ConfirmResult> = _results.asSharedFlow()

    /**
     * What the Purchases screen draws.
     */
    val state: StateFlow<RestoreState> = _state.asStateFlow()

    /**
     * Queries the purchases of every type this build sells and keeps them in [state].
     */
    fun load() {
        _state.update { it.copy(loading = true, errorCode = null) }
        query(Products.typesForThisStore, found = emptyList())
    }

    /**
     * Consumes or acknowledges one purchase from [load], reports the result through [results], then reads the purchases again
     * so the screens are current.
     *
     * @param consume `true` to consume (a coin pack can be bought again), `false` to acknowledge (the purchase stays owned until consumed).
     */
    fun confirm(purchase: PurchaseData, consume: Boolean) {
        PurchaseFlow.handle(purchase, consume) { r ->
            if (r != null) {
                val call = if (consume) "consume" else "acknowledge"
                val error = if (r.status() == PurchaseStatus.OK) null else r.errorCode() ?: "ONESDK-${r.status().name}"
                _results.tryEmit(ConfirmResult(purchase.productId(), call, r.status(), error))
            }
            load()
            PurchaseFlow.refreshOwned()   // an acknowledged subscription now shows as subscribed
        }
    }

    /**
     * Tells whether a purchase still needs work: a paid purchase not consumed (coin pack) or not acknowledged (subscription, monthly pass).
     *
     * A pending purchase needs nothing yet; it is finished once paid.
     */
    fun needsConfirm(purchase: PurchaseData): Boolean {
        if (purchase.state() != PurchaseState.PURCHASED) return false
        // a coin pack is listed only until it is consumed, even after it is acknowledged
        return Products.find(purchase.productId())?.consumable == true || !purchase.isConfirmed
    }

    /**
     * Receives purchases completed outside a purchase call: a pending payment that completed, or, on Google Play, a purchase made
     * outside the app (for example a promo code redeemed in the Play Store app). ONE store has no purchases made outside the app.
     *
     * The result of the buy button never comes here; it arrives only in its own callback.
     * This sample does not finish them here: they show up in [load], so it loads again if the list is shown.
     * Your app gives the item and consumes or acknowledges them here with [PurchaseFlow.handle].
     */
    fun onPurchasesUpdated(result: PurchasesResult) {
        if (result.status() == PurchaseStatus.OK && _state.value.purchases != null) load()
    }

    /**
     * Queries the remaining [types] one after another and collects the purchases; one call per type.
     */
    private fun query(types: List<ProductType>, found: List<PurchaseData>) {
        if (types.isEmpty()) {
            _state.update { it.copy(loading = false, purchases = found) }
            return
        }
        OneSdk.purchase.queryPurchases(types.first()) { r ->
            when (r.status()) {
                // products this sample does not sell are left out; it cannot know how to finish them
                PurchaseStatus.OK -> query(types.drop(1), found + r.purchases().filter { Products.find(it.productId()) != null })
                PurchaseStatus.FEATURE_NOT_SUPPORTED -> query(types.drop(1), found)   // the store does not have this type
                else -> _state.update { it.copy(loading = false, errorCode = r.errorCode()) }
            }
        }
    }
}
