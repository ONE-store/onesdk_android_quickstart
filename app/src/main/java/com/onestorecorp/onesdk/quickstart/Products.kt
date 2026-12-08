package com.onestorecorp.onesdk.quickstart

import com.onestorecorp.onesdk.purchase.api.ProductType

/**
 * A product this sample sells.
 *
 * [Products] holds the list. [ProductQuery] looks the products up in the store, and [PurchaseFlow] uses
 * [consumable] to pick how to confirm a purchase (consume or acknowledge).
 *
 * Immutable; thread-safe.
 *
 * @property productId the product ID registered in the ONE store Developer Center and the Play Console.
 * @property type the type the product is registered with. `AUTO` is a ONE store monthly product.
 * @property consumable `true` if the product can be bought again, so it is consumed. `false` means acknowledge.
 */
data class Product(
    val productId: String,
    val type: ProductType,
    val consumable: Boolean,
)

/**
 * The products this sample sells; all product IDs live in this one file.
 *
 * They are test products registered with the same IDs in the ONE store Developer Center and the Play Console.
 * The store does not know whether a product can be bought again, so the app decides it here.
 * Names and prices are not kept here: the screen shows the ones the store returns.
 */
object Products {
    /**
     * Coin packs. They can be bought again, so they are consumed.
     */
    val coinPacks: List<Product> = listOf(
        Product("coin_pack_starter", ProductType.INAPP, consumable = true),
        Product("coin_pack_small", ProductType.INAPP, consumable = true),
        Product("coin_pack_medium", ProductType.INAPP, consumable = true),
        Product("coin_pack_large", ProductType.INAPP, consumable = true),
        Product("coin_pack_mega", ProductType.INAPP, consumable = true),
    )

    /**
     * Character subscriptions. Each one unlocks a character while it is active; they are acknowledged.
     */
    val characterSubscriptions: List<Product> = listOf(
        Product("sub_char_hopper", ProductType.SUBS, consumable = false),
        Product("sub_char_drifter", ProductType.SUBS, consumable = false),
        Product("sub_char_warden", ProductType.SUBS, consumable = false),
        Product("sub_char_allpass", ProductType.SUBS, consumable = false),
    )

    /**
     * The monthly pass, a ONE store monthly product (`AUTO`). Google Play has no such type, so the Google Play build does not show it.
     *
     * `AUTO` is deprecated: ONE store no longer accepts new monthly products, and new ones are registered as `SUBS`.
     * It stays here for apps that already sell monthly products. Other files compare against this product instead of naming `AUTO`.
     */
    @Suppress("DEPRECATION")
    val monthlyPass: Product = Product("a500", ProductType.AUTO, consumable = false)

    /**
     * All products, in the order the Purchase screen shows them.
     */
    val all: List<Product> = coinPacks + characterSubscriptions + monthlyPass

    /**
     * The products this build sells: the monthly pass only in the ONE store build.
     *
     * Google Play has no `AUTO` type, so the Google Play build never asks for it.
     */
    val forThisStore: List<Product>
        get() = if (OneStoreFeatures.isAvailable) all else all - monthlyPass

    /**
     * The product types this build queries, one call per type: `INAPP`, `SUBS`, and `AUTO` in the ONE store build only.
     */
    val typesForThisStore: List<ProductType>
        get() = forThisStore.map { it.type }.distinct()

    /**
     * Finds a product by its ID.
     *
     * @return `null` if this sample does not sell the product.
     */
    fun find(productId: String): Product? = all.firstOrNull { it.productId == productId }
}
