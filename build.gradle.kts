// Top-level build file. Plugins are applied per-module (see app/build.gradle.kts).
// See https://developer.android.com/studio/build/setup-configure-gradle-root

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlinCompose) apply false
}


