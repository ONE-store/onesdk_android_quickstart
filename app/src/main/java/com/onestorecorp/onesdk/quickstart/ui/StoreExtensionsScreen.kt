package com.onestorecorp.onesdk.quickstart.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onestorecorp.onesdk.quickstart.Connection
import com.onestorecorp.onesdk.quickstart.ConnectionState
import com.onestorecorp.onesdk.quickstart.GooglePlayFeatures
import com.onestorecorp.onesdk.quickstart.Inventory
import com.onestorecorp.onesdk.quickstart.OneStoreFeatures
import com.onestorecorp.onesdk.quickstart.ProductQuery
import com.onestorecorp.onesdk.quickstart.PurchaseFlow
import com.onestorecorp.onesdk.quickstart.R

/**
 * Draws the Store extensions screen: the ONE store features in the ONE store build, the Google Play features in the Google Play build.
 *
 * Opened from the bottom navigation bar or the Home screen, also without a store connection. Which content shows is decided by one `null` check:
 * [OneStoreFeatures.isAvailable] (the store extension is `null` in another store's build).
 * Features are rows in groups; tapping a row runs it, and its result stays in the row.
 * When connected it calls [PurchaseFlow.refreshOwned], so the monthly pass state is current.
 */
@Composable
fun StoreExtensionsScreen(modifier: Modifier = Modifier) {
    val oneStore = OneStoreFeatures.isAvailable
    val connection by Connection.state.collectAsStateWithLifecycle()
    val connected = connection == ConnectionState.Connected
    // product names (monthly pass, account identifiers) come from the store; read them in case the Purchase screen was not opened yet
    LaunchedEffect(connected) {
        if (connected) {
            PurchaseFlow.refreshOwned()
            ProductQuery.loadIfNeeded()
        }
    }
    // the last result of each row, and the rows waiting for one; kept while the screen is shown
    val results = remember { mutableStateMapOf<String, RowResult>() }
    val running = remember { mutableStateListOf<String>() }
    val runner = RowRunner(results, running)
    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            // the call that gets this store's extension, in a code block as wide as the groups below; small enough to stay on one line
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    if (oneStore) "storeExtensions(OneStoreExtensions::class.java)" else "storeExtensions(GooglePlayExtensions::class.java)",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GroupNote(stringResource(if (oneStore) R.string.ext_null_note_onestore else R.string.ext_null_note_googleplay))
            if (oneStore) OneStoreContent(connected, runner) else GooglePlayContent(connected, runner)
        }
    }
}

/**
 * The last result of one row of [StoreExtensionsScreen], shown as a badge under the row's SDK call.
 *
 * @property status the status name, for example `LICENSED` or `USER_CANCELED`.
 * @property errorCode the error code of a failure, or `null`.
 */
private data class RowResult(val status: String, val errorCode: String?) {
    /**
     * `true` when the call succeeded (the SDK gives no error code); the badge then uses the primary color, otherwise the error color.
     */
    val ok: Boolean get() = errorCode == null
}

/**
 * Keeps the last result of each row of [StoreExtensionsScreen] and which rows are running.
 *
 * Used by [OneStoreContent] and [GooglePlayContent]; the screen makes one each time it is drawn, around state it remembers.
 */
private class RowRunner(private val results: MutableMap<String, RowResult>, private val running: MutableList<String>) {
    /**
     * Returns the last result of a row, or `null` if it has not run.
     */
    fun result(id: String): RowResult? = results[id]

    /**
     * Tells whether a row is waiting for its result.
     */
    fun isRunning(id: String): Boolean = id in running

    /**
     * Marks a row as running, then calls [call] with the function that records its result (`null` for a call that reports none).
     */
    fun run(id: String, call: (done: (RowResult?) -> Unit) -> Unit) {
        running += id
        call { result ->
            running -= id
            if (result != null) results[id] = result else results.remove(id)
        }
    }
}

/**
 * Draws the ONE store groups of [StoreExtensionsScreen]: license, the ONE store app (its screens, the store code, the installing store), and monthly pass auto-renewal.
 *
 * @param connected `false` disables the rows that need a store connection (license check, store code and auto-renewal).
 */
@Composable
private fun OneStoreContent(connected: Boolean, runner: RowRunner) {
    val activity = LocalActivity.current
    val context = LocalContext.current
    val inventory by Inventory.state.collectAsStateWithLifecycle()
    val products by ProductQuery.state.collectAsStateWithLifecycle()
    val canCheck = connected && OneStoreFeatures.hasLicenseKey && activity != null

    GroupHeader(stringResource(R.string.group_license), R.drawable.ic_lock, top = GROUP_GAP)
    ExtensionRow(0, 2, stringResource(R.string.license_check_cached), "queryLicense(activity, licenseKey)", runner, "license", enabled = canCheck) { done ->
        OneStoreFeatures.checkLicense(activity!!, skipCache = false) { r -> done(resultOf(r.status().name, r.errorCode())) }
    }
    ExtensionRow(1, 2, stringResource(R.string.license_check_strict), "strictQueryLicense(activity, licenseKey)", runner, "strictLicense", enabled = canCheck) { done ->
        OneStoreFeatures.checkLicense(activity!!, skipCache = true) { r -> done(resultOf(r.status().name, r.errorCode())) }
    }
    if (!OneStoreFeatures.hasLicenseKey) GroupNote(stringResource(R.string.license_no_key))

    GroupHeader(stringResource(R.string.onestore_app), R.drawable.ic_build, top = GROUP_GAP)
    ExtensionRow(0, 4, stringResource(R.string.ext_sign_in), "launchSignInFlow(activity, callback)", runner, "signIn", enabled = activity != null, opens = true) { done ->
        OneStoreFeatures.signIn(activity!!) { r -> done(resultOf(r.status().name, r.errorCode())) }
    }
    ExtensionRow(1, 4, stringResource(R.string.ext_update), "launchUpdateOrInstallFlow(activity, callback)", runner, "update", enabled = activity != null, opens = true) { done ->
        OneStoreFeatures.updateOrInstall(activity!!) { r -> done(resultOf(r.status().name, r.errorCode())) }
    }
    // the code itself is the result, so it shows in the badge
    ExtensionRow(2, 4, stringResource(R.string.store_code), "fetchStoreCode(callback)", runner, "storeCode", enabled = connected) { done ->
        OneStoreFeatures.fetchStoreCode { r, code ->
            done(if (code != null && r.errorCode() == null) resultOf(code, null) else resultOf(r.status().name, r.errorCode()))
        }
    }
    ExtensionRow(
        3, 4, stringResource(R.string.installed_from), "storeType(context) · " + stringResource(R.string.installed_from_desc), runner, "storeType",
        value = remember { OneStoreFeatures.storeType(context).name },
    )

    GroupHeader(stringResource(R.string.monthly_title), R.drawable.ic_calendar, top = GROUP_GAP)
    val pass = inventory.monthlyPass
    if (pass == null) {
        ExtensionRow(0, 1, stringResource(R.string.monthly_not_owned), "Inventory.monthlyPass == null", runner, "pass")
    } else {
        val renewing = pass.isAutoRenewing
        ExtensionRow(
            0, 3, products.details[pass.productId()]?.title() ?: pass.productId(), "isAutoRenewing = $renewing", runner, "pass",
            value = stringResource(if (renewing) R.string.monthly_renewing else R.string.monthly_canceled),
        )
        ExtensionRow(1, 3, stringResource(R.string.cancel_renewal), "manageRecurringProduct(purchase, CANCEL)", runner, "cancel", enabled = connected && renewing) { done ->
            OneStoreFeatures.setAutoRenewing(pass, renew = false) { r -> done(resultOf(r.status().name, r.errorCode())) }
        }
        ExtensionRow(2, 3, stringResource(R.string.reactivate), "manageRecurringProduct(purchase, REACTIVATE)", runner, "reactivate", enabled = connected && !renewing) { done ->
            OneStoreFeatures.setAutoRenewing(pass, renew = true) { r -> done(resultOf(r.status().name, r.errorCode())) }
        }
    }
    GroupNote(stringResource(R.string.monthly_note))
}

/**
 * Draws the Google Play group of [StoreExtensionsScreen]: the account identifiers on purchases.
 *
 * @param connected `false` disables reading the identifiers, which queries purchases.
 */
@Composable
private fun GooglePlayContent(connected: Boolean, runner: RowRunner) {
    val none = stringResource(R.string.none)
    val noPurchases = stringResource(R.string.account_ids_empty)
    val products by ProductQuery.state.collectAsStateWithLifecycle()
    // (product ID, account ID, profile ID) of each purchase read
    val ids = remember { mutableStateListOf<Triple<String, String, String>>() }

    GroupHeader(stringResource(R.string.account_ids_title), R.drawable.ic_card, top = GROUP_GAP)
    val count = 1 + ids.size
    ExtensionRow(0, count, stringResource(R.string.account_ids_read), "obfuscatedAccountId(purchase) · obfuscatedProfileId(purchase)", runner, "ids", enabled = connected) { done ->
        GooglePlayFeatures.readAccountIds { list, errorCode ->
            ids.clear()
            list.forEach { ids += Triple(it.productId, it.accountId ?: none, it.profileId ?: none) }
            done(if (errorCode != null) resultOf("ERROR", errorCode) else resultOf(if (list.isEmpty()) noPurchases else "OK", null))
        }
    }
    ids.forEachIndexed { i, (productId, account, profile) ->
        ExtensionRow(
            i + 1, count, products.details[productId]?.title() ?: productId, productId, runner, "id-$productId",
            value = stringResource(R.string.account_ids_value, account, profile),
        )
    }
    GroupNote(stringResource(R.string.account_ids_note))
}

/**
 * Draws one row of a group in [StoreExtensionsScreen]: the feature's name, its SDK call in monospace, and its last result as a badge.
 *
 * - The whole row is the button; a row with no [onClick] only shows a value.
 * - Under the SDK call: the last result as a badge, so a long error code wraps instead of squeezing the title.
 * - On the right: a spinner while running; otherwise the [value], or an "open" icon for a row that opens a store screen.
 *
 * @param index the row's position in its group, from 0; [count] is the group's size (both for [groupItem]).
 * @param id the key the [runner] keeps this row's result under.
 * @param opens `true` if the row opens a store screen.
 * @param onClick runs the feature; it calls `done` once with the result, or `null` if the call reports none.
 */
@Composable
private fun ExtensionRow(
    index: Int,
    count: Int,
    title: String,
    method: String,
    runner: RowRunner,
    id: String,
    enabled: Boolean = true,
    opens: Boolean = false,
    value: String? = null,
    onClick: ((done: (RowResult?) -> Unit) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val running = runner.isRunning(id)
    Row(
        modifier = Modifier.fillMaxWidth().groupItem(index, count).heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled && !running && onClick != null) { onClick?.let { runner.run(id, it) } }
            .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val result = runner.result(id)
        // the row grows smoothly when the result badge appears under the call, instead of jumping
        Column(modifier = Modifier.weight(1f).animateContentSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            CodeText(method)
            // the result goes under the call, not beside it: a long error code would otherwise squeeze the title into a narrow column
            // the last result stays while the call runs again, so the row keeps its height
            if (result != null) {
                Box(modifier = Modifier.padding(top = 4.dp)) {
                    Tag(
                        // a code that only repeats the status (ONESTORE-ALC-NOT_LICENSED) adds nothing, so only a store code is shown
                        result.errorCode?.takeUnless { it.endsWith("-${result.status}") }?.let { "${result.status} · $it" } ?: result.status,
                        if (result.ok) colors.primaryContainer else colors.errorContainer,
                        if (result.ok) colors.onPrimaryContainer else colors.onErrorContainer,
                    )
                }
            }
        }
        // the right side keeps one size whatever it shows, so the row does not jump while it runs
        Box(modifier = Modifier.heightIn(min = 24.dp).widthIn(min = 24.dp), contentAlignment = Alignment.CenterEnd) {
            when {
                running -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                value != null -> Text(value, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                opens -> Icon(painterResource(R.drawable.ic_open), contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.onSurfaceVariant)
            }
        }
    }
}

/**
 * Draws a short note under a group of [StoreExtensionsScreen].
 */
@Composable
private fun GroupNote(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Makes a row result from a status and its error code; kept short so every callback reads the same.
 */
private fun resultOf(status: String, errorCode: String?): RowResult = RowResult(status, errorCode)

/**
 * The space above each group of [StoreExtensionsScreen], in dp; wider than the Purchase screen's because each group is a different feature.
 */
private val GROUP_GAP = 28.dp
