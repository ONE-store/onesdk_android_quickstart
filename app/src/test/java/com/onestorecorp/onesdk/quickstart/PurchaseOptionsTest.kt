package com.onestorecorp.onesdk.quickstart

import com.onestorecorp.onesdk.purchase.api.ProductDetails
import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.purchase.api.ReplacementMode
import com.onestorecorp.onesdk.purchase.api.googleplay.GooglePlayPurchaseOptions
import com.onestorecorp.onesdk.purchase.api.onestore.OneStorePurchaseOptions
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

/**
 * Checks that [PurchaseOptions] turns the sheet's input into the right `PurchaseParams` for each store,
 * that its code preview matches, and that [PurchaseFlow] offers only the replacement modes the store has.
 * The sheets show exactly these values, and partners copy this code, so a wrong option here is a wrong purchase in their app.
 */
class PurchaseOptionsTest {
    private val coins = ProductDetails.builder("coin_pack_small", ProductType.INAPP).title("Small Coin Pack").price("₩3,300", 3_300_000_000, "KRW").build()
    private val sub = ProductDetails.builder("sub_char_drifter", ProductType.SUBS).title("Drifter").price("₩3,300", 3_300_000_000, "KRW").build()
    private lateinit var savedLocale: Locale

    @Before
    fun setUp() {
        savedLocale = Locale.getDefault()
        Locale.setDefault(Locale.KOREA)
    }

    @After
    fun tearDown() {
        Locale.setDefault(savedLocale)
    }

    @Test
    fun `an empty form sets no quantity and no store options`() {
        val params = PurchaseOptions.params(coins, OptionsForm(), oneStore = true)
        assertEquals(1, params.quantity())
        assertNull(params.storeOptions())
    }

    @Test
    fun `ONE store input goes into the quantity and OneStorePurchaseOptions`() {
        val form = OptionsForm(quantity = 2, developerPayload = " order-42 ", gameUserId = "player-8f21", applyPromotion = true, productName = "")
        val params = PurchaseOptions.params(coins, form, oneStore = true)
        val options = params.storeOptions() as OneStorePurchaseOptions
        assertEquals(2, params.quantity())
        assertEquals("order-42", options.developerPayload())
        assertEquals("player-8f21", options.gameUserId())
        assertTrue(options.isPromotionApplicable)
        assertNull(options.productName())
    }

    @Test
    fun `a game user ID is not sent while the promotion switch is off`() {
        val form = OptionsForm(gameUserId = "player-8f21", applyPromotion = false)
        assertNull(PurchaseOptions.params(coins, form, oneStore = true).storeOptions())
    }

    @Test
    fun `the Google Play plan ID is a base plan for a subscription and a purchase option for a one-time product`() {
        val form = OptionsForm(planId = "monthly", obfuscatedAccountId = "a3f9c1e07b")
        val forSub = PurchaseOptions.params(sub, form, oneStore = false).storeOptions() as GooglePlayPurchaseOptions
        val forCoins = PurchaseOptions.params(coins, form, oneStore = false).storeOptions() as GooglePlayPurchaseOptions
        assertEquals("monthly", forSub.basePlanId())
        assertNull(forSub.purchaseOptionId())
        assertEquals("monthly", forCoins.purchaseOptionId())
        assertNull(forCoins.basePlanId())
        assertEquals("a3f9c1e07b", forSub.obfuscatedAccountId())
    }

    @Test
    fun `the preview shows the same builder calls as the parameters`() {
        val form = OptionsForm(quantity = 2, developerPayload = "order-42")
        val expected = """
            PurchaseParams.builder(product)
              .quantity(2)
              .storeOptions(OneStorePurchaseOptions.builder()
                .developerPayload("order-42")
                .build())
              .build()
        """.trimIndent()
        assertEquals(expected, PurchaseOptions.preview(form, oneStore = true, isSubscription = false))
    }

    @Test
    fun `the total is the unit price times the quantity in the store's currency`() {
        assertEquals("₩3,300", PurchaseOptions.total(coins, 1))
        assertEquals("₩6,600", PurchaseOptions.total(coins, 2))
    }

    @Test
    fun `the payload counter counts UTF-8 bytes, not characters`() {
        assertEquals(6, PurchaseOptions.payloadBytes("주문"))
    }

    @Test
    fun `ONE store does not offer CHARGE_FULL_PRICE and Google Play does`() {
        assertFalse(ReplacementMode.CHARGE_FULL_PRICE in PurchaseFlow.replacementModes(oneStore = true))
        assertTrue(ReplacementMode.CHARGE_FULL_PRICE in PurchaseFlow.replacementModes(oneStore = false))
    }

    @Test
    fun `a more expensive subscription defaults to an upgrade and a cheaper one to a deferred change`() {
        assertEquals(ReplacementMode.CHARGE_PRORATED_PRICE, PurchaseFlow.defaultReplacementMode(7_700_000_000, 3_300_000_000))
        assertEquals(ReplacementMode.DEFERRED, PurchaseFlow.defaultReplacementMode(3_300_000_000, 7_700_000_000))
    }
}
