package com.onestorecorp.onesdk.quickstart

import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.purchase.api.PurchaseData
import com.onestorecorp.onesdk.purchase.api.PurchaseState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The subscriptions and the monthly pass the user owns.
 *
 * Immutable; thread-safe.
 *
 * @property subscriptions active character subscriptions by product ID. The purchase is kept so a subscription can be replaced.
 * @property monthlyPass the ONE store monthly pass purchase, or `null` if not owned. It is kept to manage its auto-renewal.
 */
data class InventoryState(
    val subscriptions: Map<String, PurchaseData> = emptyMap(),
    val monthlyPass: PurchaseData? = null,
)

/**
 * What the user owns, as the store last returned it; it makes no SDK call.
 *
 * - [PurchaseFlow.refreshOwned] fills it from `queryPurchases`.
 * - The Purchase screen reads it for the "Subscribed" tag and the Change subscription sheet.
 * - The Store extensions screen reads the monthly pass to manage its auto-renewal.
 *
 * Nothing is saved: the store is the source of truth, and [PurchaseFlow.refreshOwned] reads it again.
 *
 * One per app. Not thread-safe; use it on the main thread only (SDK callbacks also arrive on the main thread).
 */
object Inventory {
    private val _state = MutableStateFlow(InventoryState())

    /**
     * What the user owns, for the screens to draw.
     */
    val state: StateFlow<InventoryState> = _state.asStateFlow()

    /**
     * Replaces the owned products of one type with the store's list; a subscription that ended or was replaced is removed.
     *
     * Only paid purchases that are already acknowledged count. An unacknowledged one is finished on the Purchases screen.
     *
     * @param type `SUBS`, or the monthly pass type (`AUTO`).
     * @param purchases the purchases `queryPurchases` returned for [type].
     */
    fun replaceOwned(type: ProductType, purchases: List<PurchaseData>) {
        val owned = purchases.filter { it.state() == PurchaseState.PURCHASED && it.isConfirmed }
        _state.update {
            if (type == Products.monthlyPass.type) it.copy(monthlyPass = owned.firstOrNull())
            else it.copy(subscriptions = owned.associateBy { p -> p.productId() })
        }
    }
}
