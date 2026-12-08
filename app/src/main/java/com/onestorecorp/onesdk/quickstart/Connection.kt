// Guide pages: project-setup.md (connect), onestore/store-actions.md (sign-in and update screens)
package com.onestorecorp.onesdk.quickstart

import android.app.Activity
import com.onestorecorp.onesdk.OneSdk
import com.onestorecorp.onesdk.purchase.api.PurchaseStatus
import com.onestorecorp.onesdk.purchase.api.onestore.OneStoreCallback
import com.onestorecorp.onesdk.purchase.api.onestore.OneStoreExtensions
import com.onestorecorp.onesdk.purchase.api.onestore.OneStoreStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The state of the store connection, drawn by the connection card on the Home screen.
 */
sealed interface ConnectionState {
    /**
     * The license key has not arrived, so purchases are not configured yet. The Home screen shows "Waiting for the license key".
     */
    data object WaitingForKey : ConnectionState

    /**
     * [Connection.connect] is waiting for the store.
     */
    data object Connecting : ConnectionState

    /**
     * The store can be used. The Home screen enables Purchase and Purchases.
     */
    data object Connected : ConnectionState

    /**
     * ONE store needs the user to do something in the ONE store app first (`STORE_ACTION_REQUIRED`).
     *
     * @property storeCode what is needed: `10` sign in, `11` install or update the ONE store service, `1010` turn the ONE store app on.
     * @property errorCode shown on the card, for example `ONESTORE-10`.
     */
    data class ActionRequired(val storeCode: Int, val errorCode: String) : ConnectionState

    /**
     * The connection failed for another reason. The Home screen shows the error code and a Reconnect button.
     */
    data class Failed(val status: PurchaseStatus, val errorCode: String) : ConnectionState
}

/**
 * Connects to the store and handles `STORE_ACTION_REQUIRED` by opening the ONE store sign-in or update screen.
 *
 * - [QuickstartApplication] calls [connect] once after `configure`.
 * - The Home screen draws [state], and calls [resolve] and [connect] from the connection card.
 *
 * `connect` is optional: every purchase call connects by itself. This sample calls it at start to learn
 * whether the store can be used before showing the shop.
 *
 * One per app. Not thread-safe; call it on the main thread only (SDK callbacks also arrive on the main thread).
 */
object Connection {
    private const val STORE_CODE_SIGN_IN = 10
    private const val STORE_CODE_UPDATE_OR_INSTALL = 11

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.WaitingForKey)

    /**
     * The connection state the Home screen draws.
     */
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    /**
     * Connects to the store and updates [state] with the result.
     */
    fun connect() {
        _state.value = ConnectionState.Connecting
        OneSdk.purchase.connect { r ->
            _state.value = when (r.status()) {
                PurchaseStatus.OK -> ConnectionState.Connected
                // only ONE store reports it for now; storeCode() tells what the user must do
                PurchaseStatus.STORE_ACTION_REQUIRED -> ConnectionState.ActionRequired(r.storeCode(), r.errorCode().orEmpty())
                else -> ConnectionState.Failed(r.status(), r.errorCode().orEmpty())
            }
        }
    }

    /**
     * Opens the ONE store screen that resolves [required], then connects again if the user finished it.
     *
     * A `1010` (ONE store app turned off) has no screen to open; the card asks the user to turn the app on.
     *
     * @param activity the screen in the foreground; the ONE store screen opens over it.
     */
    fun resolve(activity: Activity, required: ConnectionState.ActionRequired) {
        // null in a Google Play build; that build never reports STORE_ACTION_REQUIRED
        val oneStore = OneSdk.purchase.storeExtensions(OneStoreExtensions::class.java) ?: return
        val afterScreen = OneStoreCallback { r ->
            // on cancel or failure, keep the card so the user can try again
            if (r.status() == OneStoreStatus.OK) connect()
        }
        when (required.storeCode) {
            STORE_CODE_SIGN_IN -> oneStore.launchSignInFlow(activity, afterScreen)
            STORE_CODE_UPDATE_OR_INSTALL -> oneStore.launchUpdateOrInstallFlow(activity, afterScreen)
        }
    }

    /**
     * Tells whether [resolve] has a screen to open for this store code.
     */
    fun canResolve(required: ConnectionState.ActionRequired): Boolean =
        required.storeCode == STORE_CODE_SIGN_IN || required.storeCode == STORE_CODE_UPDATE_OR_INSTALL

    /**
     * Tells whether the ONE store screen for this store code is the sign-in screen (otherwise update or install).
     */
    fun needsSignIn(required: ConnectionState.ActionRequired): Boolean = required.storeCode == STORE_CODE_SIGN_IN
}
