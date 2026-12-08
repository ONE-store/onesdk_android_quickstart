// =====================================================================
// settings.gradle.kts
// Gradle settings of the ONEsdk Quickstart sample. The app is the :app module (app/build.gradle.kts).
//
// ONEsdk and the ONE store SDKs come from Maven Central; AndroidX and Google Play Billing from Google's Maven repository.
// Pick the BOM version with onesdk.bom (see app/build.gradle.kts).
// =====================================================================

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "onesdk-quickstart"
include(":app")
