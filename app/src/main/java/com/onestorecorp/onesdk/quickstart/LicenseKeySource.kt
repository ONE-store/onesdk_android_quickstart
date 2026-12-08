package com.onestorecorp.onesdk.quickstart

import android.util.Log

/**
 * The place where the app fetches its license key.
 *
 * [QuickstartApplication] calls it once when the app starts, then passes the key to `configure`.
 * Keep your license key safe. How you store it, and responsibility for it, are yours.
 *
 * Make no purchase call before the key arrives, because purchase calls made before `configure` end with DEVELOPER_ERROR.
 * If the key cannot be fetched, do not start purchases; fetch it again. How to fetch it again is up to you.
 */
fun interface LicenseKeySource {
    /**
     * Fetches the license key. It may be asynchronous.
     *
     * @param onReceived called once on the main thread with the key. Not called if the key could not be fetched.
     */
    fun fetch(onReceived: (String) -> Unit)
}

/**
 * Sample [LicenseKeySource] that reads the key from the build config (`BuildConfig.LICENSE_KEY`).
 *
 * This sample keeps the license key in the build config for convenience.
 * Keep the key from being exposed: a key in a code constant or `BuildConfig` can be read as is by decompiling the app.
 * Created by [QuickstartApplication].
 */
class BuildConfigLicenseKeySource : LicenseKeySource {
    override fun fetch(onReceived: (String) -> Unit) {
        val key = BuildConfig.LICENSE_KEY
        if (key.isEmpty()) {
            // The key was not received, so purchases do not start. A released app fetches it again here, in a way you decide
            Log.e(TAG, "No license key, so purchases are not started. See \"Running this sample\" in the README")
            return
        }
        onReceived(key)
    }

    private companion object {
        const val TAG = "Quickstart"
    }
}
