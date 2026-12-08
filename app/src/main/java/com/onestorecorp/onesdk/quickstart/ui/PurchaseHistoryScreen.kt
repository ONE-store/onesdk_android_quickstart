package com.onestorecorp.onesdk.quickstart.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.purchase.api.PurchaseData
import com.onestorecorp.onesdk.purchase.api.PurchaseState
import com.onestorecorp.onesdk.quickstart.ProductQuery
import com.onestorecorp.onesdk.quickstart.Products
import com.onestorecorp.onesdk.quickstart.PurchaseRestore
import com.onestorecorp.onesdk.quickstart.R

/**
 * Draws the Purchases screen: every purchase the store returns, with consume and acknowledge on the ones that still need it.
 *
 * Opened from the bottom navigation bar, the Home screen and the "purchase complete" snackbar. It draws [PurchaseRestore.state]:
 * - Opening the screen, or pulling the list down, calls [PurchaseRestore.load].
 * - consume and acknowledge call [PurchaseRestore.confirm]; the result shows in a snackbar ([PurchaseRestore.results]).
 * - A finished purchase (an acknowledged subscription) and a pending one have no button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseHistoryScreen(modifier: Modifier = Modifier) {
    val state by PurchaseRestore.state.collectAsStateWithLifecycle()
    // the pull spinner shows only for a load the user started by pulling; the load on opening shows the bar below
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(state.loading) { if (!state.loading) pulled = false }
    // product names come from the store; read them here too in case the Purchase screen was not opened yet
    val products by ProductQuery.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        PurchaseRestore.load()
        ProductQuery.loadIfNeeded()
    }
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(Unit) {
        PurchaseRestore.results.collect { r ->
            val title = ProductQuery.details(r.productId)?.title() ?: r.productId
            val message = resources.getString(if (r.errorCode == null) R.string.confirm_done else R.string.confirm_failed, r.call, title)
            val code = "${r.call} → " + (r.errorCode?.let { "${r.status.name} · $it" } ?: "OK")
            snackbar.showSnackbar(CodeSnackbar(message, code, resources.getString(R.string.ok)))
        }
    }
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) { data -> CodeSnackbarView(data.visuals, onAction = data::performAction) } },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = pulled && state.loading,
            onRefresh = { pulled = true; PurchaseRestore.load() },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp)) {
                val side = Modifier.padding(horizontal = 28.dp)
                Text(
                    stringResource(R.string.restore_desc),
                    modifier = side,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.errorCode?.let { Text(stringResource(R.string.restore_failed, it), modifier = side.padding(top = 12.dp), color = MaterialTheme.colorScheme.error) }
                state.purchases?.let { purchases ->
                    val title = when {
                        purchases.isEmpty() -> stringResource(R.string.restore_none)
                        state.unfinishedCount > 0 -> stringResource(R.string.restore_found_unfinished, purchases.size, state.unfinishedCount)
                        else -> stringResource(R.string.restore_found, purchases.size)
                    }
                    Row(modifier = side.padding(top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        CodeText("queryPurchases → OK")
                    }
                    // unfinished purchases first: they are the ones to act on
                    val sorted = purchases.sortedByDescending(PurchaseRestore::needsConfirm)
                    sorted.forEachIndexed { i, p -> PurchaseRow(p, products.details[p.productId()]?.title() ?: p.productId(), i, sorted.size) }
                }
            }
            // drawn over the top of the list, taking no space, so the list does not jump when loading ends
            if (state.loading && !pulled) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }
    }
}

/**
 * Draws one purchase in [PurchaseHistoryScreen] as a row of a group: its name and ID, state tags, a note, and the buttons that finish it.
 *
 * @param title the product name from the store, or its ID until the name is known.
 *
 * - A coin pack not yet confirmed has acknowledge and consume; once acknowledged, only consume.
 * - A subscription or the monthly pass not yet acknowledged has acknowledge; once acknowledged, it shows "Acknowledged" and its renewal.
 * - A pending purchase has no button; it is finished once paid.
 */
@Composable
private fun PurchaseRow(purchase: PurchaseData, title: String, index: Int, count: Int) {
    val colors = MaterialTheme.colorScheme
    val pending = purchase.state() == PurchaseState.PENDING
    val consumable = Products.find(purchase.productId())?.consumable == true
    val needsConfirm = PurchaseRestore.needsConfirm(purchase)
    Column(
        modifier = Modifier.fillMaxWidth().groupItem(index, count).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        CodeText(purchase.productId())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                pending -> Tag(stringResource(R.string.restore_pending), colors.tertiaryContainer, colors.onTertiaryContainer)
                !purchase.isConfirmed -> Tag(stringResource(R.string.restore_not_confirmed), colors.errorContainer, colors.onErrorContainer)
                consumable -> Tag(stringResource(R.string.restore_not_consumed), colors.tertiaryContainer, colors.onTertiaryContainer)
                else -> {
                    Tag(stringResource(R.string.restore_acknowledged), colors.primaryContainer, colors.onPrimaryContainer)
                    // a subscription or the monthly pass keeps renewing until the user cancels it
                    if (purchase.productType() != ProductType.INAPP) {
                        Tag(
                            stringResource(if (purchase.isAutoRenewing) R.string.monthly_renewing else R.string.monthly_canceled),
                            colors.secondaryContainer, colors.onSecondaryContainer,
                        )
                    }
                }
            }
        }
        when {
            pending -> Note(stringResource(R.string.restore_pending_note))
            !purchase.isConfirmed -> Text(stringResource(R.string.restore_refund_warning), style = MaterialTheme.typography.bodySmall, color = colors.error)
            consumable -> Note(stringResource(R.string.restore_acknowledged_note))
        }
        if (needsConfirm) {
            Row(modifier = Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (consumable && !purchase.isConfirmed) {
                    OutlinedButton(onClick = { PurchaseRestore.confirm(purchase, consume = false) }) { Text(stringResource(R.string.restore_acknowledge)) }
                }
                FilledTonalButton(onClick = { PurchaseRestore.confirm(purchase, consume = consumable) }) {
                    Text(stringResource(if (consumable) R.string.restore_consume else R.string.restore_acknowledge))
                }
            }
        }
    }
}

/**
 * Draws a short grey note inside a [PurchaseRow].
 */
@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
