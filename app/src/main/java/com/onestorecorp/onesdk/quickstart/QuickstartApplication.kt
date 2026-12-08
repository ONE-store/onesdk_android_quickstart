// Guide page: project-setup.md (dependencies and initialization)
package com.onestorecorp.onesdk.quickstart

import android.app.Application
import com.onestorecorp.onesdk.OneSdk
import com.onestorecorp.onesdk.purchase.api.PurchaseConfig

/**
 * The `Application` that prepares purchases when the app starts.
 *
 * Order: `setDebugLog` → `initialize` → fetch the license key ([LicenseKeySource]) → `configure` → [Connection.connect].
 * The purchase update listener is passed to `configure` once, at app start, so purchases paid later, or on Google Play made
 * outside the app, are not missed; [PurchaseRestore.onPurchasesUpdated] receives them.
 * The Home screen enables purchases only after [Connection] reports a connection, so no purchase call comes before `configure`.
 *
 * The system creates one per app process. Not thread-safe; use it on the main thread only.
 */
class QuickstartApplication : Application() {

    // A released app replaces this with a source that fetches the key from a secure place such as your server
    private val licenseKeySource: LicenseKeySource = BuildConfigLicenseKeySource()

    override fun onCreate() {
        super.onCreate()
        OneSdk.setDebugLog(BuildConfig.DEBUG)   // logs under the tag OneSDK: adb logcat -s OneSDK
        OneSdk.initialize(this)
        // Purchase calls made before configure end with DEVELOPER_ERROR, so configure runs as soon as the key arrives
        licenseKeySource.fetch { key ->
            licenseKey = key
            OneSdk.purchase.configure(
                PurchaseConfig.builder()
                    .publicKey(key)
                    .purchasesUpdatedListener(PurchaseRestore::onPurchasesUpdated)
                    .build()
            )
            Connection.connect()
        }
    }

    companion object {
        /**
         * The license key received at start; `null` until it arrives. The license check of [OneStoreFeatures] uses it too.
         */
        var licenseKey: String? = null
            private set
    }
}
