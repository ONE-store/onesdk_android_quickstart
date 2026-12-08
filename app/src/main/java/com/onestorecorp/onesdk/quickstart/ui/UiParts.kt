package com.onestorecorp.onesdk.quickstart.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onestorecorp.onesdk.quickstart.OneStoreFeatures
import com.onestorecorp.onesdk.quickstart.R

/**
 * Draws code (a method or file name) in small monospace text, so the screen shows which code runs.
 *
 * Used on every screen next to buttons and under titles.
 */
@Composable
fun CodeText(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = color)
}

/**
 * Draws the top bar of every screen: the title, the file that holds the screen's SDK calls on the line below, and the store badge on the right.
 *
 * The app draws one above all four screens (`MainActivity`), so the badge stays in the same place and does not fade with the screens.
 *
 * @param file the feature file name, for example `PurchaseFlow.kt`; `null` on Home, which shows no file.
 */
@Composable
fun FeatureTopBar(title: String, file: String?) {
    Row(
        // the app draws edge to edge, so the bar keeps clear of the status bar itself
        modifier = Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            file?.let { CodeText(it) }
        }
        StoreBadge()
    }
}

/**
 * Draws the badge that names this build's store (ONE store or Google Play), at the right of every screen's top bar.
 *
 * The store is told by one `null` check ([OneStoreFeatures.isAvailable]).
 */
@Composable
fun StoreBadge() {
    val colors = MaterialTheme.colorScheme
    Tag(storeName(OneStoreFeatures.isAvailable), colors.secondaryContainer, colors.onSecondaryContainer)
}

/**
 * Draws a section heading in the primary color, with optional code on the right (for example `INAPP → consume`).
 *
 * Used for the sections of the Store extensions screen.
 */
@Composable
fun SectionTitle(text: String, code: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        code?.let { CodeText(it) }
    }
}

/**
 * Shapes one row of a group: the rows of a group look like one rounded box.
 *
 * - Rows are 2 dp apart, and 12 dp in from the screen edges.
 * - The outer corners of the group are rounded 20 dp; the corners where rows meet, 4 dp.
 * Apply it before `clickable`, so the ripple fills the row's shape. Used by the product groups of [PurchaseScreen].
 *
 * @param index the row's position in the group, from 0.
 * @param count the number of rows in the group.
 */
@Composable
fun Modifier.groupItem(index: Int, count: Int): Modifier {
    val top = if (index == 0) 20.dp else 4.dp
    val bottom = if (index == count - 1) 20.dp else 4.dp
    val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
    return padding(start = 12.dp, end = 12.dp, top = if (index == 0) 0.dp else 2.dp)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
}

/**
 * Draws the header above a group made with [groupItem]: a small icon and a bold title.
 *
 * @param icon the kind of the group, for example a bag for one-time products.
 * @param top the space above the header, to set the group apart from what comes before it.
 *
 * Used by the product groups of [PurchaseScreen].
 */
@Composable
fun GroupHeader(title: String, @DrawableRes icon: Int, top: Dp = 8.dp) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 28.dp, top = top, end = 28.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

/**
 * Draws a small rounded label, for a product kind (Consumable, Subscription) or a purchase state (Paid, Pending).
 *
 * Used by the sheets and the Purchases screen.
 */
@Composable
fun Tag(text: String, container: Color, content: Color) {
    Surface(shape = RoundedCornerShape(4.dp), color = container, contentColor = content) {
        Text(text, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Draws a 40 dp round icon badge, used at the start of list rows and cards on the Home screen.
 */
@Composable
fun IconBadge(@DrawableRes icon: Int, container: Color, content: Color) {
    Surface(shape = RoundedCornerShape(20.dp), color = container, contentColor = content, modifier = Modifier.size(40.dp)) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.padding(8.dp))
    }
}

/**
 * Draws a rounded block that groups one feature, used by the Store extensions and Purchases screens.
 */
@Composable
fun FeatureCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

/**
 * Returns the display name of the store this build is for, picked from the store extensions available.
 *
 * Used by the store badge at the right of every screen's top bar ([StoreBadge]).
 */
@Composable
fun storeName(oneStore: Boolean): String = stringResource(if (oneStore) R.string.store_onestore else R.string.store_googleplay)

/**
 * The snackbar content of the Purchase and Purchases screens: a message and the code that ran.
 */
class CodeSnackbar(override val message: String, val code: String, override val actionLabel: String) : SnackbarVisuals {
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Long
}

/**
 * Draws a [CodeSnackbar]: the message, the code under it, and its button. Used by the Purchase and Purchases screens.
 *
 * @param onAction the button was tapped.
 */
@Composable
fun CodeSnackbarView(visuals: SnackbarVisuals, onAction: () -> Unit) {
    Snackbar(
        modifier = Modifier.padding(16.dp),
        action = { TextButton(onClick = onAction) { Text(visuals.actionLabel.orEmpty(), color = MaterialTheme.colorScheme.inversePrimary) } },
    ) {
        Column {
            Text(visuals.message)
            (visuals as? CodeSnackbar)?.let { CodeText(it.code, color = MaterialTheme.colorScheme.inverseOnSurface) }
        }
    }
}
