// Guide pages: onestore/license-check.md, onestore/store-actions.md
package com.onestorecorp.onesdk.quickstart

import android.app.Activity
import android.content.Context
import com.onestorecorp.onesdk.OneSdk
import com.onestorecorp.onesdk.purchase.api.PurchaseData
import com.onestorecorp.onesdk.purchase.api.PurchaseResult
import com.onestorecorp.onesdk.purchase.api.PurchaseStatus
import com.onestorecorp.onesdk.purchase.api.onestore.LicenseResult
import com.onestorecorp.onesdk.purchase.api.onestore.OneStoreExtensions
import com.onestorecorp.onesdk.purchase.api.onestore.OneStoreResult
import com.onestorecorp.onesdk.purchase.api.onestore.RecurringAction
import com.onestorecorp.onesdk.purchase.api.onestore.StoreType

/**
 * The ONE store's own features: license check, the ONE store app's screens, the store code, the installing store and monthly pass auto-renewal.
 *
 * The Store extensions screen calls it in the ONE store build. Each feature comes from
 * `OneSdk.purchase.storeExtensions(OneStoreExtensions::class.java)`, which is `null` in another store's build,
 * so one `null` check ([isAvailable]) decides which screen the build shows.
 * The sign-in and update screens and [storeType] work without a store connection.
 *
 * One per app. Not thread-safe; call it on the main thread only (SDK callbacks also arrive on the main thread).
 */
object OneStoreFeatures {
    private val oneStore: OneStoreExtensions?
        get() = OneSdk.purchase.storeExtensions(OneStoreExtensions::class.java)

    /**
     * `true` in the ONE store build.
     */
    val isAvailable: Boolean
        get() = oneStore != null

    /**
     * `true` once the license key has arrived; [checkLicense] needs it.
     */
    val hasLicenseKey: Boolean
        get() = QuickstartApplication.licenseKey != null

    /**
     * Checks that the user got this app from ONE store.
     *
     * @param activity the screen in the foreground; ONE store may show its sign-in screen over it.
     * @param skipCache `true` to ask the server every time (`strictQueryLicense`); `false` lets ONE store answer from its cache (`queryLicense`).
     * @param onResult called once with the result; `LICENSED` means the user has the app.
     */
    fun checkLicense(activity: Activity, skipCache: Boolean, onResult: (LicenseResult) -> Unit) {
        val oneStore = oneStore ?: return
        val key = QuickstartApplication.licenseKey ?: return
        if (skipCache) oneStore.strictQueryLicense(activity, key, onResult)
        else oneStore.queryLicense(activity, key, onResult)
    }

    /**
     * Opens the ONE store app's sign-in screen.
     *
     * @param onResult called once; `OK` if the user signed in.
     */
    fun signIn(activity: Activity, onResult: (OneStoreResult) -> Unit) {
        oneStore?.launchSignInFlow(activity, onResult)
    }

    /**
     * Opens the screen that installs or updates the ONE store service.
     *
     * @param onResult called once; `OK` if it was installed or updated.
     */
    fun updateOrInstall(activity: Activity, onResult: (OneStoreResult) -> Unit) {
        oneStore?.launchUpdateOrInstallFlow(activity, onResult)
    }

    /**
     * Fetches the ONE store market code; your server passes it to the ONE store server-to-server API (for example to verify a purchase).
     *
     * @param onResult called once with the result and the code (`null` if it failed).
     */
    fun fetchStoreCode(onResult: (PurchaseResult, String?) -> Unit) {
        oneStore?.fetchStoreCode(onResult)
    }

    /**
     * Returns the store that installed this app. It needs no store connection.
     */
    fun storeType(context: Context): StoreType = oneStore?.storeType(context) ?: StoreType.UNKNOWN

    /**
     * Cancels or reactivates the monthly pass's auto-renewal, then reads the owned purchases again so its state is current.
     *
     * `CANCEL` stops payment from the next billing date; `REACTIVATE` undoes a cancellation.
     *
     * @param monthlyPass the monthly pass purchase from [Inventory].
     * @param renew `true` to reactivate, `false` to cancel.
     * @param onResult called once with the result.
     */
    fun setAutoRenewing(monthlyPass: PurchaseData, renew: Boolean, onResult: (PurchaseResult) -> Unit) {
        val oneStore = oneStore ?: return
        val action = if (renew) RecurringAction.REACTIVATE else RecurringAction.CANCEL
        oneStore.manageRecurringProduct(monthlyPass, action) { r ->
            if (r.status() == PurchaseStatus.OK) PurchaseFlow.refreshOwned()   // isAutoRenewing changes only in a new query
            onResult(r)
        }
    }
}
