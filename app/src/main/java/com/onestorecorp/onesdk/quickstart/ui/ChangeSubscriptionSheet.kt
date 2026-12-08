package com.onestorecorp.onesdk.quickstart.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.onestorecorp.onesdk.purchase.api.ProductDetails
import com.onestorecorp.onesdk.purchase.api.PurchaseData
import com.onestorecorp.onesdk.purchase.api.ReplacementMode
import com.onestorecorp.onesdk.quickstart.ProductQuery
import com.onestorecorp.onesdk.quickstart.Products
import com.onestorecorp.onesdk.quickstart.PurchaseFlow
import com.onestorecorp.onesdk.quickstart.R

/**
 * Draws the Change subscription sheet: the subscription being replaced, the replacement mode drop-down, a code preview and the button.
 *
 * [PurchaseScreen] opens it instead of buying when the user chooses a subscription while owning another one,
 * because buying without replacing would charge both. The drop-down lists only the modes this store has ([PurchaseFlow.replacementModes]).
 * The button calls [PurchaseFlow.changeSubscription] and closes the sheet.
 *
 * @param details the new subscription.
 * @param current the purchase of the subscription the user has.
 * @param oneStore `true` in the ONE store build.
 * @param onDismiss the sheet was closed or the change was started.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangeSubscriptionSheet(details: ProductDetails, current: PurchaseData, oneStore: Boolean, onDismiss: () -> Unit) {
    val activity = LocalActivity.current
    val currentDetails = ProductQuery.details(current.productId())
    // chosen again whenever the pair of subscriptions changes, so the default always matches the prices on screen
    var mode by rememberSaveable(details.productId(), current.productId()) {
        mutableStateOf(PurchaseFlow.defaultReplacementMode(details.priceMicros(), currentDetails?.priceMicros()))
    }

    // open fully expanded; the options scroll and the button below them stays in view
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetHeader(details, Products.find(details.productId()))

            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(painterResource(R.drawable.ic_swap), contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            stringResource(R.string.change_from, currentDetails?.title() ?: current.productId()),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    CodeText("${current.productId()} → ${details.productId()}", color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(stringResource(R.string.change_note), style = MaterialTheme.typography.bodySmall)
                }
            }

            ModeDropdown(PurchaseFlow.replacementModes(oneStore), mode, onSelect = { mode = it })

            CodePreview(
                """
                PurchaseParams.builder(product)
                  .subscriptionUpdate(
                    currentPurchase,
                    ReplacementMode.${mode.name})
                  .build()
                """.trimIndent()
            )
        }
        Button(
            onClick = {
                if (activity != null) PurchaseFlow.changeSubscription(activity, details, current, mode)
                onDismiss()
            },
            enabled = activity != null,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp).fillMaxWidth().height(48.dp),
        ) { Text(stringResource(R.string.change_subscription)) }
    }
}

/**
 * Draws the replacement mode drop-down of [ChangeSubscriptionSheet]: the chosen mode in monospace, its explanation below,
 * and a menu with each mode and its one-line explanation.
 *
 * @param modes the modes this store has, in menu order.
 * @param onSelect a mode was chosen from the menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeDropdown(modes: List<ReplacementMode>, selected: ReplacementMode, onSelect: (ReplacementMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.name,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.replacement_mode)) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            supportingText = { Text(stringResource(modeDescription(selected))) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            modes.forEach { m ->
                DropdownMenuItem(
                    text = {
                        Column {
                            CodeText(m.name, color = MaterialTheme.colorScheme.onSurface)
                            Text(stringResource(modeDescription(m)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    onClick = {
                        onSelect(m)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/**
 * Maps a replacement mode to the sentence that explains it, under the drop-down and in its menu.
 */
private fun modeDescription(mode: ReplacementMode): Int = when (mode) {
    ReplacementMode.CHARGE_PRORATED_PRICE -> R.string.mode_charge_prorated_price
    ReplacementMode.WITH_TIME_PRORATION -> R.string.mode_with_time_proration
    ReplacementMode.WITHOUT_PRORATION -> R.string.mode_without_proration
    ReplacementMode.DEFERRED -> R.string.mode_deferred
    ReplacementMode.CHARGE_FULL_PRICE -> R.string.mode_charge_full_price
}
