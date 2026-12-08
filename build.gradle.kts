// =====================================================================
// build.gradle.kts
// Top-level build file: declares the plugins once for the whole project. The app itself is the :app module (app/build.gradle.kts).
// =====================================================================

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
