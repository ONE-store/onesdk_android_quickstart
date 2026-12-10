# ONEsdk Quickstart: in-app purchases

[![Maven Central](https://img.shields.io/maven-central/v/com.onestorecorp.onesdk/onesdk-bom?label=ONEsdk%20BOM)](https://central.sonatype.com/artifact/com.onestorecorp.onesdk/onesdk-bom)
[![License: MIT-0](https://img.shields.io/badge/license-MIT--0-blue)](LICENSE.txt)
![Min API 23](https://img.shields.io/badge/minSdk-23-brightgreen)
[![Stores: ONE store | Google Play](https://img.shields.io/badge/stores-ONE%20store%20%7C%20Google%20Play-6750A4)](#what-this-sample-shows)
[![Docs](https://img.shields.io/badge/docs-developer%20guide-blue)](https://onestore-dev.gitbook.io/dev/eng/tools/onesdk/android)

English | [한국어](README.ko.md)

A small Android app that adds **in-app purchases** to an app with ONEsdk. One codebase builds for both ONE store and Google Play.

ONEsdk is an in-app purchase SDK today. Other features will come in later versions.

- **Documentation:** [ONEsdk developer guide for Android](https://onestore-dev.gitbook.io/dev/eng/tools/onesdk/android) (also in [한국어](https://onestore-dev.gitbook.io/dev/tools/onesdk/android), [简体中文](https://onestore-dev.gitbook.io/dev/chi/tools/onesdk/android), [繁體中文](https://onestore-dev.gitbook.io/dev/cht/tools/onesdk/android))
- **ONEsdk version used here:** `onesdkBom` in [`gradle/libs.versions.toml`](gradle/libs.versions.toml)

| Home | Purchase | Purchases | Store extensions |
|---|---|---|---|
| <img src="docs/images/en/home.png" width="200" alt="Home screen: connected to ONE store, with links to the Purchase, Purchases and Store extensions screens"> | <img src="docs/images/en/purchase.png" width="200" alt="Purchase screen: coin packs and subscriptions with prices from the store"> | <img src="docs/images/en/purchases.png" width="200" alt="Purchases screen: purchases to finish, with acknowledge and consume buttons"> | <img src="docs/images/en/store-extensions-onestore.png" width="200" alt="Store extensions screen in the ONE store build: license check, sign-in, update and store code"> |

- **Purchases:** ① a purchase that is not confirmed yet; the store refunds it if it is not confirmed within 3 days. ② `acknowledge` or `consume` confirms it.
- **Store extensions:** ① `storeExtensions(…)` returns the ONE store features, and `null` in other store builds. ② Features of the ONE store app: sign-in, update or install, and the store code for the server API.

## Add ONEsdk to your app

ONEsdk is on Maven Central. Make sure `settings.gradle.kts` lists `google()` and `mavenCentral()`, then set the version **only on the BOM** (`onesdk-bom`). The latest version is on the Maven Central badge above.

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(platform("com.onestorecorp.onesdk:onesdk-bom:<version>"))
    implementation("com.onestorecorp.onesdk:onesdk")
    implementation("com.onestorecorp.onesdk:onesdk-purchase-onestore")      // ONE store build
    // implementation("com.onestorecorp.onesdk:onesdk-purchase-googleplay") // Google Play build
}
```

- `onesdk`: always add it. It has `OneSdk.initialize` and `OneSdk.purchase`.
- Store adapter: one per build, for the store that build sells through. It brings in the store's SDK (ONE store IAP SDK or Play Billing Library), so don't add that yourself.
- To build for both stores from one codebase, add the adapters per flavor (`onestoreImplementation`, `googleplayImplementation`), as `app/build.gradle.kts` in this sample does.

For flavors, minSdk and initialization, see "Dependencies and initialization" in the developer guide.

## What this sample shows

The purchase flow, in the order your app runs it:

1. **Initialize and connect** to the store when the app starts.
2. **Query products**: names and prices come from the store.
3. **Purchase**, with options such as quantity, and change a subscription.
4. **Consume or acknowledge** the purchase.
5. **Finish unconfirmed purchases** by querying purchases and listening for purchase updates.

Each build flavor (`onestore`, `googleplay`) adds only that store's adapter. The app code is the same.

## Building

You need JDK 17 and the Android SDK. Android Studio installs the SDK; without it, set `ANDROID_HOME`. All dependencies come from Maven Central and Google's Maven repository.

```bash
git clone https://github.com/ONE-store/onesdk_android_quickstart.git
cd onesdk_android_quickstart
./gradlew assembleOnestoreDebug      # ONE store build
./gradlew assembleGoogleplayDebug    # Google Play build
./gradlew testOnestoreDebugUnitTest testGoogleplayDebugUnitTest
```

In Android Studio, open the folder and pick a variant (`onestoreDebug` or `googleplayDebug`) in Build Variants.

## Running on a device

To buy test products, the build must match a test app registered in the store, and the products in `Products.kt` must be registered in that app.

1. Copy `local.properties.example` to `local.properties` in the project folder. It is not in git.
2. Set the keys below. `<flavor>` is `onestore` or `googleplay`.
3. Sign in with a test account: a ONE store test ID, or a Google Play license tester.

| Key | Value |
|---|---|
| `onesdk.sample.<flavor>.applicationId` | Package name of the registered test app |
| `onesdk.sample.<flavor>.signing.properties` | Path of the signing file (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), relative to the project folder |
| `onesdk.sample.<flavor>.licenseKey` | License key of that app |
| `onesdk.sample.devOption` | ONE store target for debug builds: `onestore_00` (Korea, default) or `onestore_01` (global) |

Without a license key, the Home screen stays at "Waiting for the license key" and purchases do not start.

To see what the SDK does, read its log: `adb logcat -s OneSDK`.

## Code tour

The app is the `app` module. The ONEsdk dependencies are in `app/build.gradle.kts`, and the source files are in `app/src/main/java/com/onestorecorp/onesdk/quickstart/`.

Each step's SDK calls live in one feature file, so you can read a step from start to finish in that file. The screens (`ui/`) make no SDK calls themselves. Each feature file names its guide pages at the top. The Guide page column names pages of the developer guide above.

| Step | Screen | Feature file | SDK calls | Guide page |
|---|---|---|---|---|
| Initialize | (app start) | `QuickstartApplication.kt` | `setDebugLog`, `initialize`, `configure` | Dependencies and initialization |
| Connect | Home | `Connection.kt` | `connect`; sign-in and update screens on `STORE_ACTION_REQUIRED` | Dependencies and initialization, Handling ONE store sign-in and update screens |
| Query products | Purchase | `ProductQuery.kt` | `queryProductDetails` | Querying products |
| Purchase | Purchase | `PurchaseFlow.kt` | `purchase`, subscription change, `launchManageSubscription`; `handle`: server verification and item hooks, then `consume` or `acknowledge` | Requesting and processing purchases, Selling and changing subscriptions |
| Purchase options | Purchase options sheet | `PurchaseOptions.kt` | `PurchaseParams.quantity`, `OneStorePurchaseOptions`, `GooglePlayPurchaseOptions` | Building for Google Play |
| Finish purchases | Purchases | `PurchaseRestore.kt` | `queryPurchases`, the purchase update listener; the consume and acknowledge buttons call `PurchaseFlow.handle` | Cleaning up unacknowledged purchases and restoring purchases |

Two more files hold data, not SDK calls:

- `Products.kt`: the product IDs, and whether each is consumed (coin packs) or acknowledged (subscriptions, monthly pass).
- `Inventory.kt`: the subscriptions and the monthly pass the user owns, as `queryPurchases` last returned them.

Things to notice:

- Prices and names come from the store (`ProductDetails.formattedPrice()` and `title()`), in the store's currency.
- Choosing a subscription while you own another one opens the Change subscription sheet, because buying without replacing charges both.
- Purchases made outside the app, such as a promo code redeemed in the Play Store app, arrive through the purchase update listener (Google Play only).

### Store-specific features

The Store extensions screen shows features that only one store has. `storeExtensions(…)` returns `null` in the other store's build, so one `null` check decides what the screen shows.

| Build | Feature file | Features | Guide page |
|---|---|---|---|
| ONE store | `OneStoreFeatures.kt` | License check, sign-in, update, store code for the server API, installing store, monthly pass auto-renewal | License check |
| Google Play | `GooglePlayFeatures.kt` | Account identifiers on a purchase | Building for Google Play |

The monthly pass (`a500`) is a ONE store monthly product (`ProductType.AUTO`). This type is deprecated: ONE store no longer accepts new monthly products. It is here for apps that already sell them; register new subscriptions as `SUBS`.

## Before you copy this code

Purchases:

- **Verify on your server before giving the item.** Send the purchase token to your server and verify it with the store's server API (ONE store server API, Google Play Developer API). This sample has no server, so it skips this step; the place is marked in `PurchaseFlow.handle`.
- **Give the item, then consume or acknowledge it right away.** The store refunds a purchase that is not consumed or acknowledged within 3 days. Call `PurchaseFlow.handle` as soon as a purchase succeeds, and for purchases from the purchase update listener.
- **Give the item once per `purchaseToken`**, by the quantity on the purchase (`PurchaseData.quantity()`). The same purchase can arrive more than once.
- **Finish unconfirmed purchases when the app starts.** Query purchases at start, so purchases interrupted by a closed app are finished without the user asking.

In your app, every purchase goes through the same steps, wherever it comes from:

```mermaid
flowchart TD
  buy["Result of purchase(…)<br/>PurchaseFlow.buy"] --> handle
  listener["Purchase update listener<br/>PurchaseRestore.onPurchasesUpdated"] --> handle
  query["queryPurchases when the app starts<br/>PurchaseRestore.load"] --> handle
  handle{"PurchaseFlow.handle<br/>purchase.state()"} -->|PURCHASED| verify["Verify on your server<br/>with purchaseToken"]
  handle -->|PENDING and others| none["Give nothing<br/>a pending purchase arrives again when paid"]
  verify --> give["Give the item<br/>once per purchaseToken"]
  give --> confirm["consume: coin packs<br/>acknowledge: subscriptions, monthly pass<br/>within 3 days"]
```

This sample splits these steps so you can see each call on its own: the Purchase screen only buys, and the Purchases screen calls `consume` or `acknowledge`. It gives no items. It queries purchases each time the Purchases screen opens and when you pull its list down.

Also:

- **Keep your license key safe.** This sample keeps the key in the build config for convenience, but a key in a code constant or `BuildConfig` can be read by decompiling the app. How you store the key, and responsibility for it, are yours. Replace `LicenseKeySource` with your own way of getting the key.

## License

The sample code in this repository is licensed under MIT-0 (see `LICENSE.txt`). You may copy, modify, and use it in your apps without attribution.

ONEsdk, which this sample downloads from Maven Central, is not part of this license. ONEsdk is subject to the [One store SDK Service Terms of Use](https://m.onestore.co.kr/common/license/ONESTORE_SDK_TERMS.html), which, among other things, prohibit reverse engineering, decompiling, or modifying the SDK. The ONEstore name, logo, and icons are trademarks of One store Co., Ltd. and are not licensed under MIT-0.
