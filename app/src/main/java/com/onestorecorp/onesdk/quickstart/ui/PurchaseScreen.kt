package com.onestorecorp.onesdk.quickstart.ui

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onestorecorp.onesdk.purchase.api.ProductDetails
import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.purchase.api.PurchaseStatus
import com.onestorecorp.onesdk.quickstart.Inventory
import com.onestorecorp.onesdk.quickstart.InventoryState
import com.onestorecorp.onesdk.quickstart.OneStoreFeatures
import com.onestorecorp.onesdk.quickstart.Product
import com.onestorecorp.onesdk.quickstart.ProductQuery
import com.onestorecorp.onesdk.quickstart.Products
import com.onestorecorp.onesdk.quickstart.PurchaseEvent
import com.onestorecorp.onesdk.quickstart.PurchaseFlow
import com.onestorecorp.onesdk.quickstart.R

/**
 * Draws the Purchase screen: the products by group, and a snackbar for each result.
 *
 * Opened from the bottom navigation bar or the Home screen. When it opens it calls [ProductQuery.load] and [PurchaseFlow.refreshOwned].
 * - Tapping a product opens the Purchase options sheet, which buys with [PurchaseFlow.buy].
 * - Tapping a subscription while another one is owned opens the Change subscription sheet instead.
 * Results arrive through [PurchaseFlow.events] and show in a snackbar. consume and acknowledge happen on the
 * Purchases screen, so the "purchase complete" snackbar has a button that opens it.
 * [Inventory] tells which subscriptions are owned (the "Subscribed" tag and the Change subscription sheet).
 * The last row of the subscription group opens the store's subscription management screen ([PurchaseFlow.manageSubscriptions]).
 *
 * @param onOpenHistory the Purchases button of the "purchase complete" snackbar was tapped.
 */
@Composable
fun PurchaseScreen(onOpenHistory: () -> Unit, modifier: Modifier = Modifier) {
    val products by ProductQuery.state.collectAsStateWithLifecycle()
    val inventory by Inventory.state.collectAsStateWithLifecycle()
    val oneStore = OneStoreFeatures.isAvailable
    val activity = LocalActivity.current
    val resources = LocalResources.current
    val snackbar = remember { SnackbarHostState() }
    val openRestore by rememberUpdatedState(onOpenHistory)
    var optionsFor by rememberSaveable { mutableStateOf<String?>(null) }
    var changeTo by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        ProductQuery.load()
        PurchaseFlow.refreshOwned()
    }
    LaunchedEffect(Unit) {
        PurchaseFlow.events.collect { event ->
            val title = { id: String -> ProductQuery.details(id)?.title() ?: id }
            val (message, code) = when (event) {
                is PurchaseEvent.Purchased -> Pair(resources.getString(R.string.event_purchased, title(event.productId)), "purchase → OK")
                is PurchaseEvent.Pending -> Pair(resources.getString(R.string.event_pending, title(event.productId)), "PurchaseState.PENDING")
                is PurchaseEvent.Failed -> Pair(resources.getString(failureText(event.status)), "${event.status.name} · ${event.errorCode}")
            }
            // after a purchase the next step is consume or acknowledge, on the Purchases screen
            val purchased = event is PurchaseEvent.Purchased
            val action = resources.getString(if (purchased) R.string.feature_restore else R.string.ok)
            val result = snackbar.showSnackbar(CodeSnackbar(message, code, action))
            if (purchased && result == SnackbarResult.ActionPerformed) openRestore()
        }
    }

    // a subscription bought while another one is owned would be charged on top; offer to replace it instead
    val currentSubscription = inventory.subscriptions.values.firstOrNull()
    fun choose(product: Product) {
        if (product.type == ProductType.SUBS && currentSubscription != null) changeTo = product.productId
        else optionsFor = product.productId
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) { data -> CodeSnackbarView(data.visuals, onAction = data::performAction) } },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                // no side padding here: each product group sets its own (Modifier.groupItem)
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val side = Modifier.padding(horizontal = 12.dp)
                when {
                    products.loading -> Unit   // the bar over the top shows it
                    products.errorCode != null -> Row(modifier = side, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.products_failed, products.errorCode.orEmpty()), modifier = Modifier.weight(1f))
                        TextButton(onClick = ProductQuery::load) { Text(stringResource(R.string.retry)) }
                    }
                    products.details.isEmpty() -> Text(stringResource(R.string.products_empty), modifier = side)
                }
                ProductGroup(stringResource(R.string.section_coins), R.drawable.ic_bag, Products.coinPacks, products.details, inventory, ::choose)
                ProductGroup(
                    stringResource(R.string.section_subs), R.drawable.ic_refresh, Products.characterSubscriptions, products.details, inventory, ::choose,
                    manageWith = activity,
                )
                ProductGroup(stringResource(R.string.section_monthly), R.drawable.ic_calendar, listOf(Products.monthlyPass), products.details, inventory, ::choose)
                Text(stringResource(R.string.purchase_footnote), modifier = Modifier.padding(horizontal = 28.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // drawn over the top of the list, taking no space, so the list does not jump when loading ends
            if (products.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }
    }

    optionsFor?.let { id ->
        val details = products.details[id]
        val product = Products.find(id)
        if (details != null && product != null) PurchaseOptionsSheet(details, product, oneStore, onDismiss = { optionsFor = null })
    }
    changeTo?.let { id ->
        val details = products.details[id]
        if (details != null && currentSubscription != null) {
            ChangeSubscriptionSheet(details, currentSubscription, oneStore, onDismiss = { changeTo = null })
        }
    }
}

/**
 * Draws one product group of [PurchaseScreen]: a header, then its products as one rounded group; nothing if the store
 * returned none of its products (for example the monthly pass on Google Play).
 *
 * Each row shows the name and a "Subscribed" tag on the left, the product ID below it, and the price and kind on the right.
 * Tapping a row opens a sheet; a subscription the user already has cannot be tapped.
 *
 * @param icon the group's kind: a bag for coin packs, a renewal arrow for subscriptions, a calendar for the monthly pass.
 * @param onChoose a row was tapped.
 * @param manageWith the foreground screen, to end the group with a [ManageSubscriptionsRow]; `null` for no such row.
 */
@Composable
private fun ProductGroup(
    title: String,
    @DrawableRes icon: Int,
    group: List<Product>,
    details: Map<String, ProductDetails>,
    inventory: InventoryState,
    onChoose: (Product) -> Unit,
    manageWith: Activity? = null,
) {
    val shown = group.mapNotNull { p -> details[p.productId]?.let { p to it } }
    if (shown.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val count = shown.size + if (manageWith != null) 1 else 0
    Column {
        GroupHeader(title, icon)
        shown.forEachIndexed { i, (product, d) ->
            val owned = product.productId in inventory.subscriptions || inventory.monthlyPass?.productId() == product.productId
            Row(
                modifier = Modifier.fillMaxWidth().groupItem(i, count).heightIn(min = 64.dp)
                    .clickable(enabled = !owned) { onChoose(product) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            d.title(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (owned) Tag(stringResource(R.string.subscribed), colors.secondaryContainer, colors.onSecondaryContainer)
                    }
                    CodeText(product.productId)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        d.formattedPrice(),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (owned) colors.onSurfaceVariant else colors.primary,
                        maxLines = 1,
                    )
                    Text(stringResource(kindText(product)), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        manageWith?.let { ManageSubscriptionsRow(it, shown.size, count) }
    }
}

/**
 * Draws the last row of the subscription group in [PurchaseScreen]: opens the store's subscription management screen.
 *
 * The SDK call is the same in every store's build, so the row shows it as is. The screen reports no result, so the row only opens it.
 *
 * @param activity the screen in the foreground; the store's screen opens over it.
 * @param index the row's position in the group; [count] is the group's size (both for [groupItem]).
 */
@Composable
private fun ManageSubscriptionsRow(activity: Activity, index: Int, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().groupItem(index, count).heightIn(min = 64.dp)
            .clickable { PurchaseFlow.manageSubscriptions(activity) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.manage_subscriptions), style = MaterialTheme.typography.titleSmall)
            CodeText("OneSdk.purchase.launchManageSubscription(activity, null)")
        }
        Icon(painterResource(R.drawable.ic_open), contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Maps a product to the kind shown under its price: consumable, subscription or monthly.
 */
private fun kindText(product: Product): Int = when {
    product.consumable -> R.string.kind_consumable
    product.productId == Products.monthlyPass.productId -> R.string.kind_monthly
    else -> R.string.kind_subscription
}

/**
 * Maps a failure's status to its message; the snackbar always shows the error code too.
 *
 * Only statuses where the user can do something get their own message. The rest show "Purchase failed".
 */
private fun failureText(status: PurchaseStatus): Int = when (status) {
    PurchaseStatus.PAYMENT_FAILED -> R.string.failed_payment
    PurchaseStatus.SERVICE_UNAVAILABLE -> R.string.failed_try_later
    PurchaseStatus.ITEM_ALREADY_OWNED -> R.string.failed_owned
    PurchaseStatus.STORE_ACTION_REQUIRED -> R.string.failed_store_action
    else -> R.string.failed_generic
}
