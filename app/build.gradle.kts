import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Secrets are hardcoded on purpose for now (private repo, single user). Anyone with access to
// the repo can sign APKs as this app; move these back to CI secrets before sharing it.
val releaseKeystorePassword = "UFExP3neUUNb3boICa2SI0LO"
val releaseKeyAlias = "aligulite"

// Aligulac NG bearer token (`alg:...`) for higher rate limits. None issued yet; reads are anonymous.
val aligulacToken = ""

// Legacy Aligulac API key. Kept for reference only: the NG API does not accept it, and sending
// it as a bearer token would get public reads rejected.
val aligulacLegacyApiKey = "0ovLW3I9JlqiMt4aae94"

android {
    namespace = "app.aligulite"
    compileSdk = 37

    defaultConfig {
        // Changing applicationId later means a fresh install and a lost cache.
        applicationId = "app.aligulite"
        minSdk = 37
        targetSdk = 37
        versionCode = providers.environmentVariable("VERSION_CODE").map { it.toInt() }.getOrElse(1)
        versionName = providers.environmentVariable("VERSION_NAME").getOrElse("0.1.0-dev")

        buildConfigField("String", "ALIGULAC_API_BASE", "\"https://api.aligulac.com/v1/\"")
        buildConfigField("String", "ALIGULAC_TOKEN", "\"$aligulacToken\"")
        buildConfigField("String", "ALIGULAC_LEGACY_API_KEY", "\"$aligulacLegacyApiKey\"")
    }

    signingConfigs {
        create("release") {
            storeFile = file("release.jks")
            storePassword = releaseKeystorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeystorePassword
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        // The build runs on JDK 25; the app bytecode targets 21, the newest level
        // D8/R8 is known to accept for Android.
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.room3.runtime)
    implementation(libs.androidx.sqlite.framework)
    ksp(libs.androidx.room3.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
