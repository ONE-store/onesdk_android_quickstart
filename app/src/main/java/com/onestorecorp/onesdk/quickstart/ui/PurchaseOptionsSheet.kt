package com.onestorecorp.onesdk.quickstart.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onestorecorp.onesdk.purchase.api.ProductDetails
import com.onestorecorp.onesdk.purchase.api.ProductType
import com.onestorecorp.onesdk.quickstart.OptionsForm
import com.onestorecorp.onesdk.quickstart.Product
import com.onestorecorp.onesdk.quickstart.Products
import com.onestorecorp.onesdk.quickstart.PurchaseFlow
import com.onestorecorp.onesdk.quickstart.PurchaseOptions
import com.onestorecorp.onesdk.quickstart.R

/**
 * Draws the Purchase options sheet: quantity, the store's own options, a code preview and the Buy button.
 *
 * [PurchaseScreen] opens it when a product row is tapped. It shows only the fields of this build's store:
 * - ONE store: quantity (consumables only), developer payload; under More options a promotion game user ID and the product name.
 * - Google Play: base plan ID or purchase option ID, obfuscated account ID; under More options the offer ID, profile ID and personalized price.
 * Buy builds the parameters with [PurchaseOptions.params], passes them to [PurchaseFlow.buy] and closes the sheet.
 *
 * @param details the product as the store returned it.
 * @param oneStore `true` in the ONE store build.
 * @param onDismiss the sheet was closed or Buy was tapped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseOptionsSheet(details: ProductDetails, product: Product, oneStore: Boolean, onDismiss: () -> Unit) {
    val activity = LocalActivity.current
    var form by remember(details.productId()) { mutableStateOf(OptionsForm()) }
    var moreOptions by rememberSaveable { mutableStateOf(false) }
    val isSubscription = details.type() == ProductType.SUBS
    val payloadBytes = PurchaseOptions.payloadBytes(form.developerPayload)
    val tooLong = payloadBytes > PurchaseOptions.DEVELOPER_PAYLOAD_MAX_BYTES ||
        form.obfuscatedAccountId.length > PurchaseOptions.OBFUSCATED_ID_MAX_CHARS ||
        form.obfuscatedProfileId.length > PurchaseOptions.OBFUSCATED_ID_MAX_CHARS

    // open fully expanded; the options scroll and the button below them stays in view
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetHeader(details, product)

            if (oneStore) {
                if (product.consumable) {
                    QuantityStepper(form.quantity) { form = form.copy(quantity = it) }
                }
                OptionField(
                    stringResource(R.string.developer_payload), form.developerPayload,
                    help = stringResource(R.string.developer_payload_help),
                    counter = stringResource(R.string.bytes_counter, payloadBytes, PurchaseOptions.DEVELOPER_PAYLOAD_MAX_BYTES),
                    isError = payloadBytes > PurchaseOptions.DEVELOPER_PAYLOAD_MAX_BYTES,
                ) { form = form.copy(developerPayload = it) }
            } else {
                OptionField(
                    stringResource(if (isSubscription) R.string.base_plan_id else R.string.purchase_option_id), form.planId,
                    help = stringResource(if (isSubscription) R.string.base_plan_help else R.string.purchase_option_help),
                ) { form = form.copy(planId = it) }
                OptionField(
                    stringResource(R.string.account_id), form.obfuscatedAccountId,
                    help = stringResource(R.string.account_id_help),
                    counter = stringResource(R.string.chars_counter, form.obfuscatedAccountId.length, PurchaseOptions.OBFUSCATED_ID_MAX_CHARS),
                    isError = form.obfuscatedAccountId.length > PurchaseOptions.OBFUSCATED_ID_MAX_CHARS,
                ) { form = form.copy(obfuscatedAccountId = it) }
            }

            HorizontalDivider()
            TextButton(onClick = { moreOptions = !moreOptions }, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.more_options), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(if (oneStore) R.string.more_options_onestore_desc else R.string.more_options_play_desc),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Icon(painterResource(if (moreOptions) R.drawable.ic_up else R.drawable.ic_down), contentDescription = null)
            }
            if (moreOptions && oneStore) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OptionField(stringResource(R.string.game_user_id), form.gameUserId, modifier = Modifier.weight(1f)) {
                        form = form.copy(gameUserId = it)
                    }
                    LabeledSwitch(stringResource(R.string.apply), form.applyPromotion) { form = form.copy(applyPromotion = it) }
                }
                OptionField(
                    stringResource(R.string.product_name), form.productName,
                    help = stringResource(R.string.product_name_help), placeholder = details.title(), monospace = false,
                ) { form = form.copy(productName = it) }
            }
            if (moreOptions && !oneStore) {
                OptionField(stringResource(R.string.offer_id), form.offerId) { form = form.copy(offerId = it) }
                OptionField(
                    stringResource(R.string.profile_id), form.obfuscatedProfileId,
                    counter = stringResource(R.string.chars_counter, form.obfuscatedProfileId.length, PurchaseOptions.OBFUSCATED_ID_MAX_CHARS),
                    isError = form.obfuscatedProfileId.length > PurchaseOptions.OBFUSCATED_ID_MAX_CHARS,
                ) { form = form.copy(obfuscatedProfileId = it) }
                LabeledSwitch(stringResource(R.string.offer_personalized), form.offerPersonalized) { form = form.copy(offerPersonalized = it) }
            }

            CodePreview(PurchaseOptions.preview(form, oneStore, isSubscription))
            if (!oneStore) {
                Text(stringResource(R.string.quantity_on_payment_screen), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Button(
            onClick = {
                if (activity != null) PurchaseFlow.buy(activity, PurchaseOptions.params(details, form, oneStore))
                onDismiss()
            },
            enabled = !tooLong && activity != null,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp).fillMaxWidth().height(48.dp),
        ) {
            val total = PurchaseOptions.total(details, form.quantity)
            Text(
                when {
                    isSubscription || details.productId() == Products.monthlyPass.productId -> stringResource(R.string.subscribe)
                    total != null -> stringResource(R.string.buy_total, total)
                    else -> stringResource(R.string.buy)
                }
            )
        }
    }
}

/**
 * Draws the product name, its kind, its ID and its price at the top of a sheet.
 *
 * Used by [PurchaseOptionsSheet] and [ChangeSubscriptionSheet].
 */
@Composable
internal fun SheetHeader(details: ProductDetails, product: Product?) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(details.title(), style = MaterialTheme.typography.titleLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    product?.consumable == true -> Tag(stringResource(R.string.kind_consumable), colors.secondaryContainer, colors.onSecondaryContainer)
                    details.productId() == Products.monthlyPass.productId -> Tag(stringResource(R.string.kind_monthly), colors.tertiaryContainer, colors.onTertiaryContainer)
                    else -> Tag(stringResource(R.string.kind_subscription), colors.tertiaryContainer, colors.onTertiaryContainer)
                }
                CodeText(details.productId())
            }
        }
        Text(details.formattedPrice(), style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * Draws the code a sheet will run, in a monospace block above its button.
 *
 * Used by [PurchaseOptionsSheet] and [ChangeSubscriptionSheet].
 */
@Composable
internal fun CodePreview(code: String) {
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
        Text(
            code,
            modifier = Modifier.padding(12.dp),
            // the smallest type, so a builder call fits on one line
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Draws the quantity row of [PurchaseOptionsSheet], with − and + buttons; the quantity never goes below 1.
 *
 * @param onChange the quantity changed.
 */
@Composable
private fun QuantityStepper(quantity: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.quantity), style = MaterialTheme.typography.bodyLarge)
            CodeText("PurchaseParams.quantity")
        }
        OutlinedIconButton(onClick = { onChange(quantity - 1) }, enabled = quantity > 1) {
            Text("−", modifier = Modifier.padding(bottom = 2.dp))
        }
        Text("$quantity", modifier = Modifier.width(32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        OutlinedIconButton(onClick = { onChange(quantity + 1) }) { Text("+") }
    }
}

/**
 * Draws one text field of [PurchaseOptionsSheet], with help text on the left and a counter on the right below it.
 *
 * @param counter shown below on the right, for example `19 / 200 bytes`; `null` for none.
 * @param monospace `true` for IDs and codes.
 * @param onChange the text changed.
 */
@Composable
private fun OptionField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    help: String? = null,
    counter: String? = null,
    isError: Boolean = false,
    placeholder: String? = null,
    monospace: Boolean = true,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        isError = isError,
        textStyle = if (monospace) MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace) else MaterialTheme.typography.bodyLarge,
        supportingText = if (help == null && counter == null) null else {
            {
                Row {
                    Text(help.orEmpty(), modifier = Modifier.weight(1f))
                    counter?.let { Text(it) }
                }
            }
        },
    )
}

/**
 * Draws a switch with its label, used by [PurchaseOptionsSheet] for on/off options.
 *
 * @param onChange the switch was toggled.
 */
@Composable
private fun LabeledSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
