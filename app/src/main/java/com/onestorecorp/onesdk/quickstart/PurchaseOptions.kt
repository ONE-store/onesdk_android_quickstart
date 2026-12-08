// Guide pages: build-for-google-play.md (Google Play options), purchase/buy-and-confirm.md (ONE store options)
package com.onestorecorp.onesdk.quickstart

import com.onestorecorp.onesdk.purchase.api.ProductDetails
import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.purchase.api.PurchaseParams
import com.onestorecorp.onesdk.purchase.api.StorePurchaseOptions
import com.onestorecorp.onesdk.purchase.api.googleplay.GooglePlayPurchaseOptions
import com.onestorecorp.onesdk.purchase.api.onestore.OneStorePurchaseOptions
import java.text.NumberFormat
import java.util.Currency

/**
 * What the user entered in the Purchase options sheet. An empty text field means "not set".
 *
 * Immutable; thread-safe.
 *
 * @property quantity how many to buy at once; ONE store consumables only. Google Play asks on its payment screen.
 * @property developerPayload ONE store: text returned unchanged on the purchase, up to 200 bytes.
 * @property gameUserId ONE store: the game user ID a promotion is applied to; used only when [applyPromotion] is on.
 * @property productName ONE store: the name shown on the payment screen instead of the registered one.
 * @property planId Google Play: the base plan ID of a subscription, or the purchase option ID of a one-time product.
 * @property obfuscatedAccountId Google Play: a hash of your user's account, up to 64 characters. Not personal data.
 * @property offerId Google Play: the subscription offer to buy.
 * @property obfuscatedProfileId Google Play: a hash of the profile within the account, up to 64 characters.
 * @property offerPersonalized Google Play: `true` if the price was personalized for this user (shown on the payment screen in the EU).
 */
data class OptionsForm(
    val quantity: Int = 1,
    val developerPayload: String = "",
    val gameUserId: String = "",
    val applyPromotion: Boolean = false,
    val productName: String = "",
    val planId: String = "",
    val obfuscatedAccountId: String = "",
    val offerId: String = "",
    val obfuscatedProfileId: String = "",
    val offerPersonalized: Boolean = false,
)

/**
 * Turns an [OptionsForm] into `PurchaseParams`, for the Purchase options sheet.
 *
 * The quantity goes in the common `PurchaseParams.quantity`. Everything else goes in the store's own options,
 * set with `storeOptions(…)`: `OneStorePurchaseOptions` in the ONE store build, `GooglePlayPurchaseOptions` in the Google Play build.
 * The sheet builds the parameters here and passes them to [PurchaseFlow.buy]; [preview] shows the same call as code.
 *
 * Stateless; thread-safe.
 */
object PurchaseOptions {
    /**
     * The longest ONE store developer payload, in UTF-8 bytes.
     */
    const val DEVELOPER_PAYLOAD_MAX_BYTES = 200

    /**
     * The longest Google Play obfuscated account or profile ID, in characters.
     */
    const val OBFUSCATED_ID_MAX_CHARS = 64

    /**
     * Builds the parameters for one purchase.
     *
     * @param details the product as [ProductQuery] returned it.
     * @param oneStore `true` in the ONE store build; picks which store options are set.
     */
    fun params(details: ProductDetails, form: OptionsForm, oneStore: Boolean): PurchaseParams {
        val builder = PurchaseParams.builder(details)
        if (form.quantity > 1) builder.quantity(form.quantity)
        storeOptions(details, form, oneStore)?.let { builder.storeOptions(it) }
        return builder.build()
    }

    /**
     * Returns the Kotlin code that [params] runs, for the preview at the bottom of the sheet.
     *
     * @param oneStore `true` in the ONE store build.
     */
    fun preview(form: OptionsForm, oneStore: Boolean, isSubscription: Boolean): String = buildString {
        appendLine("PurchaseParams.builder(product)")
        if (form.quantity > 1) appendLine("  .quantity(${form.quantity})")
        val lines = if (oneStore) oneStoreLines(form) else googlePlayLines(form, isSubscription)
        if (lines.isNotEmpty()) {
            val builder = if (oneStore) "OneStorePurchaseOptions" else "GooglePlayPurchaseOptions"
            appendLine("  .storeOptions($builder.builder()")
            lines.forEach { appendLine("    $it") }
            appendLine("    .build())")
        }
        append("  .build()")
    }

    /**
     * Returns the price of [quantity] units in the store's currency, for the Buy button; the store's own text for one unit.
     *
     * `null` if the store gave no currency code, so the total cannot be formatted.
     */
    fun total(details: ProductDetails, quantity: Int): String? {
        if (quantity <= 1) return details.formattedPrice()
        val currency = runCatching { Currency.getInstance(details.currencyCode()) }.getOrNull() ?: return null
        val format = NumberFormat.getCurrencyInstance().apply {
            this.currency = currency
            maximumFractionDigits = currency.defaultFractionDigits
        }
        return format.format(details.priceMicros() * quantity / 1_000_000.0)
    }

    /**
     * Returns the size of a developer payload in UTF-8 bytes, for the counter under its field.
     */
    fun payloadBytes(payload: String): Int = payload.toByteArray(Charsets.UTF_8).size

    /**
     * Builds the store's own options, or `null` if the user set none; kept apart so [params] reads as one builder chain.
     */
    private fun storeOptions(details: ProductDetails, form: OptionsForm, oneStore: Boolean): StorePurchaseOptions? {
        if (oneStore) {
            if (oneStoreLines(form).isEmpty()) return null
            val b = OneStorePurchaseOptions.builder()
            form.developerPayload.ifNotBlank { b.developerPayload(it) }
            if (form.applyPromotion) form.gameUserId.ifNotBlank { b.applyPromotion(it) }
            form.productName.ifNotBlank { b.productName(it) }
            return b.build()
        }
        if (googlePlayLines(form, details.type() == ProductType.SUBS).isEmpty()) return null
        val b = GooglePlayPurchaseOptions.builder()
        // a subscription takes a base plan; a one-time product takes a purchase option
        form.planId.ifNotBlank { if (details.type() == ProductType.SUBS) b.basePlanId(it) else b.purchaseOptionId(it) }
        form.offerId.ifNotBlank { b.offerId(it) }
        form.obfuscatedAccountId.ifNotBlank { b.obfuscatedAccountId(it) }
        form.obfuscatedProfileId.ifNotBlank { b.obfuscatedProfileId(it) }
        if (form.offerPersonalized) b.offerPersonalized(true)
        return b.build()
    }

    /**
     * Returns the ONE store builder calls the form sets, one per line; shared by [storeOptions] and [preview].
     */
    private fun oneStoreLines(form: OptionsForm): List<String> = buildList {
        form.developerPayload.ifNotBlank { add(".developerPayload(\"$it\")") }
        if (form.applyPromotion) form.gameUserId.ifNotBlank { add(".applyPromotion(\"$it\")") }
        form.productName.ifNotBlank { add(".productName(\"$it\")") }
    }

    /**
     * Returns the Google Play builder calls the form sets, one per line; shared by [storeOptions] and [preview].
     */
    private fun googlePlayLines(form: OptionsForm, isSubscription: Boolean): List<String> = buildList {
        form.planId.ifNotBlank { add(if (isSubscription) ".basePlanId(\"$it\")" else ".purchaseOptionId(\"$it\")") }
        form.offerId.ifNotBlank { add(".offerId(\"$it\")") }
        form.obfuscatedAccountId.ifNotBlank { add(".obfuscatedAccountId(\"$it\")") }
        form.obfuscatedProfileId.ifNotBlank { add(".obfuscatedProfileId(\"$it\")") }
        if (form.offerPersonalized) add(".offerPersonalized(true)")
    }

    /**
     * Runs [block] with the trimmed text if it is not blank; keeps the "empty means not set" rule in one place.
     */
    private inline fun String.ifNotBlank(block: (String) -> Unit) {
        val trimmed = trim()
        if (trimmed.isNotEmpty()) block(trimmed)
    }
}
