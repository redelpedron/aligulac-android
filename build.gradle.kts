// Plugins are declared here with `apply false` so every module shares one classpath.
// Declaring the Compose compiler plugin at the Kotlin version below also lifts the
// Kotlin Gradle plugin that AGP 9's built-in Kotlin uses to that same version.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
