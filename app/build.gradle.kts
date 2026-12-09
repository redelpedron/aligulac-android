import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Release signing comes from environment variables that CI fills from GitHub Actions secrets;
// no keystore or password lives in the repo. If any of the four is missing, e.g. on a developer
// machine, the release build is left unsigned and the debug build, lint and unit tests are
// unaffected. CI checks the secrets up front so it never ships that.
val releaseSigning: Map<String, String>? =
    listOf("KEYSTORE_FILE", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
        .associateWith { providers.environmentVariable(it).orNull.orEmpty() }
        .takeIf { env -> env.values.none { it.isBlank() } }

// Aligulac NG bearer token (`alg:...`) for higher rate limits. None issued yet; reads are anonymous.
val aligulacToken = ""

// Legacy Aligulac API key. Kept for reference only: the NG API does not accept it, and sending
// it as a bearer token would get public reads rejected.
val aligulacLegacyApiKey = "0ovLW3I9JlqiMt4aae94"

android {
    namespace = "app.aligulacandroid"
    compileSdk = 37

    defaultConfig {
        // Changing applicationId later means a fresh install and a lost cache.
        applicationId = "app.aligulacandroid"
        // 24 is what the AndroidX/Compose releases pinned in libs.versions.toml require. Bumping
        // them can raise the floor; the build then fails and names the library.
        minSdk = 24
        targetSdk = 37
        versionCode = providers.environmentVariable("VERSION_CODE").map { it.toInt() }.getOrElse(1)
        versionName = providers.environmentVariable("VERSION_NAME").getOrElse("0.1.0-dev")

        buildConfigField("String", "ALIGULAC_API_BASE", "\"https://api.aligulac.com/v1/\"")
        buildConfigField("String", "ALIGULAC_TOKEN", "\"$aligulacToken\"")
        buildConfigField("String", "ALIGULAC_LEGACY_API_KEY", "\"$aligulacLegacyApiKey\"")
    }

    signingConfigs {
        releaseSigning?.let { env ->
            create("release") {
                storeFile = file(env.getValue("KEYSTORE_FILE"))
                storePassword = env.getValue("KEYSTORE_PASSWORD")
                keyAlias = env.getValue("KEY_ALIAS")
                keyPassword = env.getValue("KEY_PASSWORD")
            }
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
            signingConfig = releaseSigning?.let { signingConfigs.getByName("release") }
        }
    }

    compileOptions {
        // The build runs on JDK 25; the app bytecode targets 21, the newest level
        // D8/R8 is known to accept for Android.
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
        // java.time (LocalDate, Instant, ZoneId) is only in the platform from API 26.
        isCoreLibraryDesugaringEnabled = true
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

    coreLibraryDesugaring(libs.desugar.jdk.libs)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
