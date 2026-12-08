// =====================================================================
// app/build.gradle.kts
// The ONEsdk Quickstart sample app: it prepares purchases when the app starts, then buys a product, grants it and confirms it.
//
// Flavor dimension "store": onestore and googleplay. Each flavor adds only that store's adapter.
//
// [Build properties - set in local.properties (not in git) or as -P<key>=<value> on the command line (-P wins)]
//   onesdk.bom              ONEsdk BOM version. Default 1.0.0; set it to try another version, such as a release candidate
//
// [local.properties only - values read only to run this sample, at build time; they are not kept in the repository or logs]
//   onesdk.sample.<flavor>.applicationId       package of the test app registered in that store (default com.onestorecorp.onesdk.quickstart.<flavor>)
//   onesdk.sample.<flavor>.signing.properties  path of that app's signing file (storeFile, storePassword, keyAlias, keyPassword).
//                                              A relative path is resolved from the project root folder; a relative storeFile from the signing file's folder.
//                                              Without it, the debug key
//   onesdk.sample.<flavor>.licenseKey          that store's license key. This sample keeps it in the build config for convenience.
//                                              A key in a code constant or BuildConfig can be read as is by decompiling the app
//   onesdk.sample.devOption                    ONE store debug binding target (onestore_03 is Billing Lab). Default onestore_00
// =====================================================================

import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun localProp(key: String): String? = localProperties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
fun flavorProp(flavor: String, key: String): String? = localProp("onesdk.sample.$flavor.$key")

val stores = listOf("onestore", "googleplay")
val bomVersion = providers.gradleProperty("onesdk.bom").orNull?.trim()?.takeIf { it.isNotEmpty() }
    ?: localProp("onesdk.bom")
    ?: "1.0.0"

android {
    namespace = "com.onestorecorp.onesdk.quickstart"
    compileSdk = 37

    defaultConfig {
        minSdk = 23 // the same as the SDK
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        // shown at the bottom of the Home screen
        buildConfigField("String", "ONESDK_BOM_VERSION", "\"$bomVersion\"")
    }

    flavorDimensions += "store"
    productFlavors {
        stores.forEach { flavor ->
            create(flavor) {
                dimension = "store"
                isDefault = flavor == "onestore" // the variant Android Studio's Build Variants picks first
                applicationId = flavorProp(flavor, "applicationId") ?: "com.onestorecorp.onesdk.quickstart.$flavor"
                // This sample keeps the license key in the build config for convenience (BuildConfigLicenseKeySource).
                // A key in a code constant or BuildConfig can be read as is by decompiling the app
                buildConfigField("String", "LICENSE_KEY", "\"${flavorProp(flavor, "licenseKey").orEmpty().replace("\"", "")}\"")
            }
        }
    }

    // Each flavor signs with its signing file if set, otherwise with the debug key
    signingConfigs {
        stores.forEach { flavor ->
            // a relative path is resolved from the project root folder (an absolute path is used as is)
            val propsFile = flavorProp(flavor, "signing.properties")?.let { rootProject.file(it) } ?: return@forEach
            check(propsFile.exists()) { "onesdk.sample.$flavor.signing.properties file not found: ${propsFile.path}" }
            val signing = Properties().apply { propsFile.inputStream().use { load(it) } }
            // never put values in the message; name only the missing key
            fun required(key: String): String = signing.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
                ?: error("signing file ($flavor) has no $key - needs storeFile, storePassword, keyAlias, keyPassword")
            create(flavor) {
                val store = File(required("storeFile"))
                val dir = propsFile.parentFile
                storeFile = if (store.isAbsolute) store
                else listOf(dir.resolve(store.path), dir.resolve(store.name)).firstOrNull { it.exists() }
                    ?: error("storeFile of the signing file ($flavor) not found (looked in ${dir.path})")
                storePassword = required("storePassword")
                keyAlias = required("keyAlias")
                keyPassword = required("keyPassword")
            }
        }
    }
    // A build type's signing config wins over the flavor's, so the debug-key fallback is set per flavor here
    productFlavors.configureEach { signingConfig = signingConfigs.findByName(name) ?: signingConfigs.getByName("debug") }

    buildTypes {
        getByName("debug") {
            // onestore:dev_option in the src/debug manifest; it is not left in the release manifest
            manifestPlaceholders["onestoreDevOption"] = localProp("onesdk.sample.devOption") ?: "onestore_00"
            // AGP presets the debug key on the debug build type, which would win over the flavor's signing, so clear it
            signingConfig = null
        }
        getByName("release") {
            // R8 runs with the SDK's consumer rules only; the app adds no keep rules
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    testOptions {
        // let stub calls such as android.util.Log return default values in JVM unit tests
        unitTests.isReturnDefaultValues = true
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Compose - the BOM aligns ui, foundation and material3 (stable versions only)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3.stable)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)

    // SDK - the BOM (onesdk.bom) aligns the versions of the ONEsdk modules
    fun sdk(artifact: String) = "com.onestorecorp.onesdk:$artifact"
    implementation(platform("com.onestorecorp.onesdk:onesdk-bom:$bomVersion"))
    implementation(sdk("onesdk"))
    // one store adapter per flavor; the adapter brings in the store-neutral implementation (onesdk-purchase)
    "onestoreImplementation"(sdk("onesdk-purchase-onestore"))
    "googleplayImplementation"(sdk("onesdk-purchase-googleplay"))
}
