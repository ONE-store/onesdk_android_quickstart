// Guide pages: purchase/buy-and-confirm.md, purchase/subscriptions.md, purchase/server-verification.md
package com.onestorecorp.onesdk.quickstart

import android.app.Activity
import com.onestorecorp.onesdk.OneSdk
import com.onestorecorp.onesdk.purchase.api.ProductDetails
import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.purchase.api.PurchaseData
import com.onestorecorp.onesdk.purchase.api.PurchaseParams
import com.onestorecorp.onesdk.purchase.api.PurchaseResult
import com.onestorecorp.onesdk.purchase.api.PurchaseState
import com.onestorecorp.onesdk.purchase.api.PurchaseStatus
import com.onestorecorp.onesdk.purchase.api.ReplacementMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * A purchase result that [PurchaseFlow] reports to the Purchase screen, which shows it in a snackbar.
 */
sealed interface PurchaseEvent {
    /**
     * The payment completed. The purchase is not consumed or acknowledged yet; the Purchases screen does that ([PurchaseRestore]).
     */
    data class Purchased(val productId: String) : PurchaseEvent

    /**
     * The payment is not complete yet (for example, a cash payment on Google Play).
     * When it completes, the purchase arrives through the purchase update listener ([PurchaseRestore.onPurchasesUpdated]).
     */
    data class Pending(val productId: String) : PurchaseEvent

    /**
     * The purchase failed. The screen picks its message from [status] and always shows [errorCode], for support inquiries.
     */
    data class Failed(val status: PurchaseStatus, val errorCode: String) : PurchaseEvent
}

/**
 * Buys a product, and consumes or acknowledges a purchase: the purchase flow of this sample.
 *
 * - The Purchase screen calls [buy] (Purchase options sheet), [changeSubscription] and [manageSubscriptions].
 *   It only buys: the result reaches the screen through [events] as "purchase complete", and the purchase stays unconfirmed.
 * - The Purchases screen consumes or acknowledges each purchase with [handle] ([PurchaseRestore.confirm]).
 *   In your app the order is always: verify on your server → give the item → `consume` or `acknowledge`.
 *
 * This sample keeps buying and confirming apart so each step can be seen on its own.
 * Your app usually calls [handle] right after a purchase succeeds: the store refunds a purchase that is not confirmed within 3 days.
 *
 * One per app. Not thread-safe; call it on the main thread only (SDK callbacks also arrive on the main thread).
 */
object PurchaseFlow {
    private val _events = MutableSharedFlow<PurchaseEvent>(extraBufferCapacity = 16)

    /**
     * Purchase results for the Purchase screen. Results produced while no screen is subscribed are not kept.
     */
    val events: SharedFlow<PurchaseEvent> = _events.asSharedFlow()

    /**
     * Buys a product with prepared parameters, for example from [PurchaseOptions.params] (quantity and store options).
     *
     * @param activity the screen in the foreground; the store's payment screen opens over it.
     */
    fun buy(activity: Activity, params: PurchaseParams) {
        OneSdk.purchase.purchase(activity, params) { r -> onPurchaseResult(r) }
    }

    /**
     * Replaces the subscription the user has with another one (upgrade, downgrade, crossgrade).
     *
     * Buying the new subscription without this would charge both. The change creates a new purchase with a new
     * `purchaseToken`, which is acknowledged like any other purchase (Purchases screen).
     * After the change the owned subscriptions are read again, so the replaced one drops out.
     *
     * @param activity the screen in the foreground; the store's payment screen opens over it.
     * @param details the new subscription.
     * @param current the purchase of the subscription being replaced, from [Inventory].
     * @param mode how the change takes effect; one of [replacementModes].
     */
    fun changeSubscription(activity: Activity, details: ProductDetails, current: PurchaseData, mode: ReplacementMode) {
        val params = PurchaseParams.builder(details)
            .subscriptionUpdate(current, mode)
            .build()
        OneSdk.purchase.purchase(activity, params) { r ->
            onPurchaseResult(r)
            if (r.status() == PurchaseStatus.OK) refreshOwned()
        }
    }

    /**
     * Opens the store's subscription management screen, with the list of the user's subscriptions.
     *
     * One call for every store: the SDK opens the screen of the store in the build (ONE store or Google Play), so there is no store check.
     * Pass a subscription's purchase instead of `null` to open that subscription's page.
     * It needs no store connection and reports no result.
     *
     * @param activity the screen in the foreground; the store's screen opens over it.
     */
    fun manageSubscriptions(activity: Activity) {
        OneSdk.purchase.launchManageSubscription(activity, null)
    }

    /**
     * Returns the replacement modes this store has, in the order the sheet shows them. ONE store has no `CHARGE_FULL_PRICE`.
     *
     * @param oneStore `true` in the ONE store build.
     */
    fun replacementModes(oneStore: Boolean): List<ReplacementMode> = buildList {
        add(ReplacementMode.CHARGE_PRORATED_PRICE)
        add(ReplacementMode.WITH_TIME_PRORATION)
        add(ReplacementMode.WITHOUT_PRORATION)
        add(ReplacementMode.DEFERRED)
        if (!oneStore) add(ReplacementMode.CHARGE_FULL_PRICE)
    }

    /**
     * Returns the mode the sheet selects first: `CHARGE_PRORATED_PRICE` for a more expensive subscription, `DEFERRED` otherwise.
     *
     * @param newPriceMicros the price of the new subscription, in millionths of the currency unit.
     * @param currentPriceMicros the price of the current one, or `null` if unknown.
     */
    fun defaultReplacementMode(newPriceMicros: Long, currentPriceMicros: Long?): ReplacementMode =
        if (currentPriceMicros == null || newPriceMicros > currentPriceMicros) ReplacementMode.CHARGE_PRORATED_PRICE
        else ReplacementMode.DEFERRED

    /**
     * Handles one purchase by its state: consumes or acknowledges a paid one, leaves the rest alone.
     *
     * [PurchaseRestore.confirm] calls it for a purchase found by `queryPurchases`.
     *
     * @param purchase a purchase from a purchase call, the listener or `queryPurchases`.
     * @param consume `true` to consume (the product can be bought again), `false` to acknowledge (the user keeps owning it).
     * By default a consumable is consumed; only a one-time product (`INAPP`) can be consumed.
     * @param onFinished called once when handling ends, with the result of `consume` or `acknowledge`; `null` if neither was called
     * (a pending purchase, or one already acknowledged that is not consumed).
     */
    fun handle(
        purchase: PurchaseData,
        consume: Boolean = Products.find(purchase.productId())?.consumable == true,
        onFinished: (PurchaseResult?) -> Unit = {},
    ) {
        when (purchase.state()) {
            PurchaseState.PURCHASED -> {
                // 1. Verify on your server: send purchase.purchaseToken() to your server and check it with the store's
                //    server API (ONE store server API, Google Play Developer API). Go on only if it passes.
                // 2. Give the item: add coins by purchase.quantity() (Google Play lets the user change the quantity on the
                //    payment screen), or unlock the subscription. Give it once per purchaseToken; the same purchase can arrive again.
                // This sample has no server and no items, so it skips both steps. Do not skip them in your app.
                confirm(purchase, consume, onFinished)
            }
            else -> onFinished(null)   // PENDING (not paid yet), CANCELED, REFUNDED: give nothing
        }
    }

    /**
     * Reads the active subscriptions and the monthly pass again, so [Inventory] matches the store.
     *
     * The Purchase screen and the Store extensions screen call it when they open.
     */
    fun refreshOwned() {
        for (type in Products.typesForThisStore - ProductType.INAPP) {
            OneSdk.purchase.queryPurchases(type) { r ->
                when (r.status()) {
                    PurchaseStatus.OK -> Inventory.replaceOwned(type, r.purchases())
                    PurchaseStatus.FEATURE_NOT_SUPPORTED -> Unit   // the store does not have this type
                    else -> Unit   // keep what is shown; the next refresh tries again
                }
            }
        }
    }

    /**
     * Sorts the result of a purchase call by status and reports it; kept apart because [buy] and [changeSubscription] share it.
     */
    private fun onPurchaseResult(result: PurchaseResult) {
        when (result.status()) {
            PurchaseStatus.OK -> result.purchase()?.let { p ->
                // a pending purchase is not paid yet; it arrives through the listener when it is
                val event = if (p.state() == PurchaseState.PENDING) PurchaseEvent.Pending(p.productId()) else PurchaseEvent.Purchased(p.productId())
                _events.tryEmit(event)
            }
            PurchaseStatus.USER_CANCELED, PurchaseStatus.PURCHASE_IN_PROGRESS -> Unit   // the user closed it, or tapped twice
            // ITEM_ALREADY_OWNED: an unconfirmed purchase of it remains; the Purchases screen finds and confirms it
            else -> _events.tryEmit(PurchaseEvent.Failed(result.status(), errorCodeOf(result)))
        }
    }

    /**
     * Consumes or acknowledges a paid purchase; kept apart so the two calls read side by side.
     */
    private fun confirm(purchase: PurchaseData, consume: Boolean, onFinished: (PurchaseResult?) -> Unit) {
        // if the call fails, the purchase stays and the Purchases screen finds it again
        when {
            consume -> OneSdk.purchase.consume(purchase, onFinished)
            !purchase.isConfirmed -> OneSdk.purchase.acknowledge(purchase, onFinished)
            else -> onFinished(null)
        }
    }

    /**
     * Returns the result's error code. The SDK's `errorCode()` is `null` only for `OK`; the fallback keeps the type non-null.
     */
    private fun errorCodeOf(result: PurchaseResult): String = result.errorCode() ?: "ONESDK-${result.status().name}"
}
