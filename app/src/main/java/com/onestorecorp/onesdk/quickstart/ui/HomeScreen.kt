package com.onestorecorp.onesdk.quickstart.ui

import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onestorecorp.onesdk.quickstart.BuildConfig
import com.onestorecorp.onesdk.quickstart.Connection
import com.onestorecorp.onesdk.quickstart.ConnectionState
import com.onestorecorp.onesdk.quickstart.OneStoreFeatures
import com.onestorecorp.onesdk.quickstart.R
import com.onestorecorp.onesdk.quickstart.Screen

/**
 * Draws the Home screen: the store connection card, the feature list and the SDK version.
 *
 * [MainActivity][com.onestorecorp.onesdk.quickstart.MainActivity] shows it first. It draws [Connection.state].
 * Purchase and Purchases are enabled only once connected; Store extensions opens without a connection.
 *
 * @param onOpen a feature row was tapped; the screen to open.
 */
@Composable
fun HomeScreen(onOpen: (Screen) -> Unit, modifier: Modifier = Modifier) {
    val connection by Connection.state.collectAsStateWithLifecycle()
    val oneStore = OneStoreFeatures.isAvailable
    val connected = connection == ConnectionState.Connected
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // at least as tall as the screen, so the version line sits at the bottom; it scrolls when the content is taller
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                // no side padding here: the feature rows reach the screen edges, so their ripple fills the whole row
                Column(
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    ConnectionCard(connection, storeName(oneStore), modifier = Modifier.padding(horizontal = 16.dp))
                    Column {
                        Text(
                            stringResource(if (connected) R.string.home_features else R.string.home_features_disabled),
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FeatureRow(
                            R.drawable.ic_bag, stringResource(R.string.feature_purchase), stringResource(R.string.feature_purchase_desc),
                            "PurchaseFlow.kt", enabled = connected, color = BadgeColor.PRIMARY, onClick = { onOpen(Screen.PURCHASE) },
                        )
                        FeatureRow(
                            R.drawable.ic_receipt, stringResource(R.string.feature_restore), stringResource(R.string.feature_restore_desc),
                            "PurchaseRestore.kt", enabled = connected, color = BadgeColor.NEUTRAL, onClick = { onOpen(Screen.HISTORY) },
                        )
                        FeatureRow(
                            R.drawable.ic_store, stringResource(R.string.feature_extensions),
                            stringResource(
                                when {
                                    !connected && oneStore -> R.string.feature_extensions_desc_offline
                                    oneStore -> R.string.feature_extensions_desc_onestore
                                    else -> R.string.feature_extensions_desc_googleplay
                                }
                            ),
                            if (oneStore) "OneStoreFeatures.kt" else "GooglePlayFeatures.kt",
                            enabled = true, color = BadgeColor.TERTIARY, onClick = { onOpen(Screen.STORE_EXTENSIONS) },
                        )
                    }
                }
            }
            Text(
                stringResource(R.string.home_footer, BuildConfig.ONESDK_BOM_VERSION, BuildConfig.FLAVOR, BuildConfig.BUILD_TYPE),
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Draws the connection card of [HomeScreen] for each [ConnectionState], with Sign in or Update and Reconnect buttons when needed.
 *
 * Sign in and Update call [Connection.resolve]; Reconnect calls [Connection.connect].
 */
@Composable
private fun ConnectionCard(state: ConnectionState, store: String, modifier: Modifier = Modifier) {
    val activity = LocalActivity.current
    val colors = MaterialTheme.colorScheme
    val attention = state is ConnectionState.ActionRequired || state is ConnectionState.Failed
    val container = if (attention) colors.tertiaryContainer else colors.surfaceContainerLow
    val content = if (attention) colors.onTertiaryContainer else colors.onSurface
    val title: String
    val body: String?
    val code: String
    when (state) {
        ConnectionState.WaitingForKey -> {
            title = stringResource(R.string.conn_waiting_title)
            body = stringResource(R.string.conn_waiting_body)
            code = "LicenseKeySource.fetch() · QuickstartApplication.kt"
        }
        ConnectionState.Connecting -> {
            title = stringResource(R.string.conn_connecting_title, store)
            body = null
            code = "connect() · Connection.kt"
        }
        ConnectionState.Connected -> {
            title = stringResource(R.string.conn_connected_title, store)
            body = stringResource(R.string.conn_connected_body)
            code = "connect() → OK · Connection.kt"
        }
        is ConnectionState.ActionRequired -> {
            val signIn = Connection.needsSignIn(state)
            title = stringResource(
                when {
                    signIn -> R.string.conn_sign_in_title
                    Connection.canResolve(state) -> R.string.conn_update_title
                    else -> R.string.conn_enable_title
                }
            )
            body = stringResource(
                when {
                    signIn -> R.string.conn_sign_in_body
                    Connection.canResolve(state) -> R.string.conn_update_body
                    else -> R.string.conn_enable_body
                }
            )
            code = "STORE_ACTION_REQUIRED · ${state.errorCode}"
        }
        is ConnectionState.Failed -> {
            title = stringResource(R.string.conn_failed_title, store)
            body = stringResource(R.string.conn_failed_body)
            code = "${state.status.name} · ${state.errorCode}"
        }
    }
    Surface(shape = RoundedCornerShape(12.dp), color = container, contentColor = content, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                IconBadge(
                    icon = when (state) {
                        ConnectionState.Connected -> R.drawable.ic_check
                        is ConnectionState.ActionRequired -> if (Connection.needsSignIn(state)) R.drawable.ic_lock else R.drawable.ic_refresh
                        is ConnectionState.Failed -> R.drawable.ic_warn
                        else -> R.drawable.ic_clock   // waiting for the key, or connecting
                    },
                    container = if (attention) colors.tertiary else colors.primaryContainer,
                    content = if (attention) colors.onTertiary else colors.onPrimaryContainer,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    body?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    CodeText(code, color = if (attention) content else colors.onSurfaceVariant)
                }
            }
            if (attention) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    TextButton(onClick = Connection::connect) { Text(stringResource(R.string.conn_reconnect), color = content) }
                    if (state is ConnectionState.ActionRequired && Connection.canResolve(state) && activity != null) {
                        Button(
                            onClick = { Connection.resolve(activity, state) },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
                        ) {
                            Text(stringResource(if (Connection.needsSignIn(state)) R.string.conn_sign_in else R.string.conn_update))
                        }
                    }
                }
                if (state is ConnectionState.ActionRequired && Connection.canResolve(state)) {
                    CodeText(
                        if (Connection.needsSignIn(state)) "launchSignInFlow() · Connection.kt" else "launchUpdateOrInstallFlow() · Connection.kt",
                        color = content,
                    )
                }
            }
        }
    }
}

/**
 * Draws one row of the feature list of [HomeScreen]: icon, name, description, its feature file and a chevron.
 *
 * @param file the feature file that holds the screen's SDK calls.
 * @param enabled `false` dims the row and ignores taps.
 * @param color the icon badge color; each feature has its own so the three rows tell apart at a glance.
 * @param onClick the row was tapped.
 */
@Composable
private fun FeatureRow(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    file: String,
    enabled: Boolean,
    color: BadgeColor,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconBadge(
            icon,
            // pale colors that suit the theme; the middle one is neutral because the secondary container looks almost like the primary one
            container = when (color) {
                BadgeColor.PRIMARY -> colors.primaryContainer
                BadgeColor.NEUTRAL -> colors.surfaceContainerHighest
                BadgeColor.TERTIARY -> colors.tertiaryContainer
            },
            content = when (color) {
                BadgeColor.PRIMARY -> colors.onPrimaryContainer
                BadgeColor.NEUTRAL -> colors.onSurfaceVariant
                BadgeColor.TERTIARY -> colors.onTertiaryContainer
            },
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            if (enabled) CodeText(file)
        }
        if (enabled) Icon(painterResource(R.drawable.ic_right), contentDescription = null, tint = colors.onSurfaceVariant)
    }
}

/**
 * The Material 3 color role of a feature row's icon badge on [HomeScreen]: Purchase, Purchases and Store extensions each use one.
 */
enum class BadgeColor {
    /**
     * Primary container (pale purple); used by Purchase.
     */
    PRIMARY,

    /**
     * Surface container highest (neutral grey); used by Purchases.
     */
    NEUTRAL,

    /**
     * Tertiary container (pale rose); used by Store extensions.
     */
    TERTIARY,
}
