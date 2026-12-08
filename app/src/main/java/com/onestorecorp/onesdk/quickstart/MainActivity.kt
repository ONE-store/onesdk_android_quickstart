package com.onestorecorp.onesdk.quickstart

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onestorecorp.onesdk.quickstart.ui.FeatureTopBar
import com.onestorecorp.onesdk.quickstart.ui.HomeScreen
import com.onestorecorp.onesdk.quickstart.ui.PurchaseScreen
import com.onestorecorp.onesdk.quickstart.ui.QuickstartTheme
import com.onestorecorp.onesdk.quickstart.ui.PurchaseHistoryScreen
import com.onestorecorp.onesdk.quickstart.ui.StoreExtensionsScreen

/**
 * The screens of this sample, one tab each in the bottom navigation bar, in tab order.
 */
enum class Screen {
    /**
     * The connection card and the feature list. The app starts here.
     */
    HOME,

    /**
     * Products by group; tapping one opens a sheet ([PurchaseFlow]).
     */
    PURCHASE,

    /**
     * The purchases the user owns, to consume or acknowledge ([PurchaseRestore]).
     */
    HISTORY,

    /**
     * The store's own features ([OneStoreFeatures] or [GooglePlayFeatures], depending on the build).
     */
    STORE_EXTENSIONS,
}

/**
 * The sample's only Activity; it draws the current [Screen].
 *
 * Moving between screens is a bottom navigation bar and a `when` on a saved [Screen] value, with no navigation library,
 * so screen code stays out of the way of the purchase code. The back button returns to Home. The screens make no SDK call themselves; they call the feature files.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuickstartTheme {
                QuickstartApp()
            }
        }
    }
}

/**
 * How long one screen fades into the next, in milliseconds; long enough for the touch ripple of the tapped row to show.
 */
private const val SCREEN_FADE_MS = 300

/**
 * Draws the top bar, the bottom navigation bar and the current screen; the back button goes back to Home. Used by [MainActivity].
 *
 * Purchase and Purchases are enabled only once [Connection] reports a connection, so no purchase call comes before `configure`.
 */
@Composable
private fun QuickstartApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val connected = Connection.state.collectAsStateWithLifecycle().value == ConnectionState.Connected
    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }
    // one top bar for every screen, outside the fade below, so the store badge stays still while screens change
    Scaffold(
        topBar = { TopBarFor(screen) },
        bottomBar = { BottomBar(screen, connected, onSelect = { screen = it }) },
    ) { padding ->
        // the screens draw inside the bar's padding; consuming it keeps a screen's own Scaffold from adding it again
        val modifier = Modifier.padding(padding).consumeWindowInsets(padding)
        // a short fade keeps the tapped screen on view while it leaves, so its ripple shows even on a quick tap
        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn(tween(SCREEN_FADE_MS)) togetherWith fadeOut(tween(SCREEN_FADE_MS)) },
            label = "screen",
        ) { current ->
            when (current) {
                Screen.HOME -> HomeScreen(onOpen = { screen = it }, modifier = modifier)
                Screen.PURCHASE -> PurchaseScreen(onOpenHistory = { screen = Screen.HISTORY }, modifier = modifier)
                Screen.HISTORY -> PurchaseHistoryScreen(modifier = modifier)
                Screen.STORE_EXTENSIONS -> StoreExtensionsScreen(modifier = modifier)
            }
        }
    }
}

/**
 * Draws the top bar of [QuickstartApp] for a screen: its title and the feature file that holds its SDK calls (none on Home).
 */
@Composable
private fun TopBarFor(screen: Screen) {
    when (screen) {
        Screen.HOME -> FeatureTopBar(stringResource(R.string.home_title), file = null)
        Screen.PURCHASE -> FeatureTopBar(stringResource(R.string.purchase_title), "PurchaseFlow.kt")
        Screen.HISTORY -> FeatureTopBar(stringResource(R.string.feature_restore), "PurchaseRestore.kt")
        Screen.STORE_EXTENSIONS -> FeatureTopBar(
            stringResource(R.string.feature_extensions),
            if (OneStoreFeatures.isAvailable) "OneStoreFeatures.kt" else "GooglePlayFeatures.kt",
        )
    }
}

/**
 * Draws the bottom navigation bar of [QuickstartApp]: one tab per [Screen].
 *
 * @param connected `false` disables Purchase and Purchases.
 * @param onSelect a tab was tapped; the screen to show.
 */
@Composable
private fun BottomBar(current: Screen, connected: Boolean, onSelect: (Screen) -> Unit) {
    NavigationBar {
        Screen.entries.forEach { s ->
            val (icon, label) = when (s) {
                Screen.HOME -> R.drawable.ic_home to R.string.nav_home
                Screen.PURCHASE -> R.drawable.ic_bag to R.string.feature_purchase
                Screen.HISTORY -> R.drawable.ic_receipt to R.string.nav_restore
                Screen.STORE_EXTENSIONS -> R.drawable.ic_store to R.string.nav_extensions
            }
            NavigationBarItem(
                selected = s == current,
                onClick = { onSelect(s) },
                enabled = connected || s == Screen.HOME || s == Screen.STORE_EXTENSIONS,
                icon = { Icon(painterResource(icon), contentDescription = null) },
                label = { Text(stringResource(label), maxLines = 1) },
            )
        }
    }
}
