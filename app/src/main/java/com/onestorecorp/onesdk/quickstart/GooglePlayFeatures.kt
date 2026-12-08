// Guide page: build-for-google-play.md
package com.onestorecorp.onesdk.quickstart

import com.onestorecorp.onesdk.OneSdk
import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.purchase.api.PurchaseData
import com.onestorecorp.onesdk.purchase.api.PurchaseStatus
import com.onestorecorp.onesdk.purchase.api.googleplay.GooglePlayExtensions

/**
 * The account identifiers stored on one purchase.
 *
 * Immutable; thread-safe.
 *
 * @property accountId the `obfuscatedAccountId` passed when buying, or `null` if none was passed.
 * @property profileId the `obfuscatedProfileId` passed when buying, or `null` if none was passed.
 */
data class AccountIds(val productId: String, val accountId: String?, val profileId: String?)

/**
 * Google Play's own feature: the account identifiers on a purchase.
 *
 * The Store extensions screen calls it in the Google Play build. Each feature comes from
 * `OneSdk.purchase.storeExtensions(GooglePlayExtensions::class.java)`, which is `null` in another store's build,
 * so one `null` check ([isAvailable]) decides which screen the build shows.
 *
 * One per app. Not thread-safe; call it on the main thread only (SDK callbacks also arrive on the main thread).
 */
object GooglePlayFeatures {
    private val googlePlay: GooglePlayExtensions?
        get() = OneSdk.purchase.storeExtensions(GooglePlayExtensions::class.java)

    /**
     * `true` in the Google Play build.
     */
    val isAvailable: Boolean
        get() = googlePlay != null

    /**
     * Reads the account identifiers stored on the user's purchases: the values passed in `GooglePlayPurchaseOptions` when buying.
     *
     * Use them to check, on your server or in the app, that a purchase belongs to the signed-in user.
     *
     * @param onResult called once with one entry per owned purchase, or with the error code of a failed query.
     */
    fun readAccountIds(onResult: (ids: List<AccountIds>, errorCode: String?) -> Unit) {
        query(listOf(ProductType.INAPP, ProductType.SUBS), emptyList(), onResult)
    }

    /**
     * Queries the remaining [types] one after another and reads the identifiers of each purchase; one call per type.
     */
    private fun query(types: List<ProductType>, found: List<AccountIds>, onResult: (List<AccountIds>, String?) -> Unit) {
        val googlePlay = googlePlay ?: return onResult(found, null)
        if (types.isEmpty()) return onResult(found, null)
        OneSdk.purchase.queryPurchases(types.first()) { r ->
            if (r.status() != PurchaseStatus.OK) return@queryPurchases onResult(found, r.errorCode())
            val ids = r.purchases().map { p: PurchaseData ->
                AccountIds(p.productId(), googlePlay.obfuscatedAccountId(p), googlePlay.obfuscatedProfileId(p))
            }
            query(types.drop(1), found + ids, onResult)
        }
    }
}
