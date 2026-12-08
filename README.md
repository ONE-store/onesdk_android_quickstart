# ONEsdk Quickstart sample

A small app that shows how to use ONEsdk from start to finish: initialize and connect, look up products, buy them with or without options, change a subscription, consume or acknowledge purchases, and use each store's own features.

The same code builds for ONE store and Google Play. Each build flavor adds only that store's adapter.

## Before you copy this code

- **Keep your license key safe.** How you store it, and responsibility for it, are yours. This sample keeps the key in the build config for convenience. Keep the key from being exposed: a key in a code constant or `BuildConfig` can be read as is by decompiling the app. Replace `LicenseKeySource` with your own way of getting the key.
- **Verify on your server before giving the item.** Before giving the item for a purchase, send its purchase token to your server and verify it with the store's server API (ONE store server API, Google Play Developer API). This sample has no server, so it skips this step; the place is marked in `PurchaseFlow.handle`.
- **Give the item, then consume or acknowledge, right after a purchase.** To show each call on its own, this sample only buys on the Purchase screen ("Purchase complete"), and calls `consume` or `acknowledge` from the Purchases screen. It gives no items. Your app gives the item and calls `PurchaseFlow.handle` as soon as a purchase succeeds, and for purchases from the purchase update listener: the store refunds a purchase that is not consumed or acknowledged within 3 days. Give the item once per `purchaseToken`, by the quantity on the purchase (`PurchaseData.quantity()`); the same purchase can arrive more than once.
- **Finish unconfirmed purchases at start.** This sample lists them, with every other purchase the store returns, each time the Purchases screen opens and when you pull its list down. Your app should run the same query when it starts, so purchases interrupted by a closed app are finished without the user asking.

## Screens and files

A bottom navigation bar moves between Home and three screens (Purchase and Purchases are enabled once connected). Each screen's SDK calls live in one feature file, so you can read a feature from start to finish in that file. The screens (`ui/`) make no SDK call themselves.

The app is the `app` module: the ONEsdk dependencies are in `app/build.gradle.kts`, and the files below are in `app/src/main/java/com/onestorecorp/onesdk/quickstart/`.

| Screen | Feature file | SDK calls | Guide page |
|---|---|---|---|
| (app start) | `QuickstartApplication.kt` | `setDebugLog` · `initialize` · `configure` | `project-setup.md` |
| Home: connection card | `Connection.kt` | `connect`, sign-in and update screens on `STORE_ACTION_REQUIRED` | `project-setup.md` · `onestore/store-actions.md` |
| Purchase | `ProductQuery.kt` | `queryProductDetails` | `purchase/query-products.md` |
| Purchase | `PurchaseFlow.kt` | `purchase`, subscription change, `launchManageSubscription` (one call for both stores); `handle`: server verification and item hooks → `consume` / `acknowledge` | `purchase/buy-and-confirm.md` · `purchase/subscriptions.md` |
| Purchase options sheet | `PurchaseOptions.kt` | `PurchaseParams.quantity`, `OneStorePurchaseOptions`, `GooglePlayPurchaseOptions` | `build-for-google-play.md` |
| Purchases | `PurchaseRestore.kt` | `queryPurchases` (every purchase the store returns), the purchase update listener; the consume and acknowledge buttons call `PurchaseFlow.handle` | `purchase/pending-purchases.md` |
| Store extensions (ONE store build) | `OneStoreFeatures.kt` | license check, sign-in, update, store code for the server API, installing store, monthly pass auto-renewal | `onestore/license-check.md` |
| Store extensions (Google Play build) | `GooglePlayFeatures.kt` | account identifiers on a purchase | `build-for-google-play.md` |

Two more files are not SDK code:

- `Products.kt` — the product IDs, and whether each is consumed by default (coin packs) or acknowledged (subscriptions, monthly pass). On the Purchases screen a coin pack can also be acknowledged first and consumed later.
- `Inventory.kt` — the subscriptions and the monthly pass the user owns, as `queryPurchases` last returned them.

Things to notice:

- Prices and names come from the store (`ProductDetails.formattedPrice()` and `title()`), in the store's currency. The app makes none of its own.
- Choosing a subscription while you own another one opens the Change subscription sheet, because buying without replacing charges both.
- `storeExtensions(…)` returns `null` in another store's build, so one `null` check decides what the Store extensions screen shows, and which store the badge at the top right of every screen names.
- Purchases made outside the app (for example a promo code redeemed in the Play Store app) exist only on Google Play; they arrive through the purchase update listener.
- The monthly pass (`a500`) is a ONE store monthly product (`ProductType.AUTO`). This type is deprecated: ONE store no longer accepts new monthly products. It is here for apps that already sell them; register new subscriptions as `SUBS`.

## Building this sample

You need JDK 17 and the Android SDK (Android Studio installs it; otherwise set `ANDROID_HOME`). All dependencies come from Maven Central and Google's Maven repository.

```bash
git clone https://github.com/ONE-store/onesdk_android_quickstart.git
cd onesdk_android_quickstart
./gradlew assembleOnestoreDebug      # ONE store build
./gradlew assembleGoogleplayDebug    # Google Play build
./gradlew testOnestoreDebugUnitTest testGoogleplayDebugUnitTest
```

You can also open the folder in Android Studio and pick a variant (`onestoreDebug` or `googleplayDebug`) in Build Variants.

The ONEsdk version is set by its BOM, `1.0.0` by default. To try another version, set `onesdk.bom`: `./gradlew -Ponesdk.bom=<version> assembleOnestoreDebug`, or the same key in `local.properties`.

## Running this sample

To buy test products, the build must match a test app registered in the store, with the products in `Products.kt` registered. For this sample only, set these keys in `local.properties` in the project folder (not in git; copy `local.properties.example`). `<flavor>` is `onestore` or `googleplay`.

| Key | Meaning |
|---|---|
| `onesdk.sample.<flavor>.applicationId` | Package name of the registered test app |
| `onesdk.sample.<flavor>.signing.properties` | Path of the signing file (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), relative to the project folder |
| `onesdk.sample.<flavor>.licenseKey` | License key of that app |
| `onesdk.sample.devOption` | ONE store debug binding target (`onestore_03` for Billing Lab) |

Without a license key the Home screen stays at "Waiting for the license key" and purchases do not start. You also need a test account: a ONE store test ID, or a Google Play license tester.

To see what the SDK does, read its log: `adb logcat -s OneSDK`.

For the full documentation, see the ONEsdk developer guide<!-- TODO(guide-url) -->. The guide page paths in the table above, and at the top of each feature file, are relative to the guide's English pages.

## License

The sample code in this repository is licensed under MIT-0 (see `LICENSE.txt`). You may copy, modify, and use it in your apps without attribution.

ONEsdk, which this sample downloads from Maven Central, is not part of this license. ONEsdk is subject to the [One store SDK Service Terms of Use](https://m.onestore.co.kr/common/license/ONESTORE_SDK_TERMS.html), which, among other things, prohibit reverse engineering, decompiling, or modifying the SDK. The ONEstore name, logo, and icons are trademarks of One store Co., Ltd. and are not licensed under MIT-0.
