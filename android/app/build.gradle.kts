import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ---------------------------------------------------------------------------
// Auto-versioning: v{major} | v{major}.{hotfix} | v{major}.{hotfix}.{beta}
// ---------------------------------------------------------------------------
val versionFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionFile.exists()) FileInputStream(versionFile).use { load(it) }
}
var vCode = versionProps.getProperty("versionCode", "1").toInt()
var vMajor = versionProps.getProperty("major", "1").toInt()
var vHotfix = versionProps.getProperty("hotfix", "0").toInt()
var vBeta = versionProps.getProperty("beta", "1").toInt()
val bumpType = (project.findProperty("bumpType") as String?) ?: versionProps.getProperty("bumpType", "beta")

val isReleaseBuild = gradle.startParameter.taskNames.any {
    it.contains("Release", ignoreCase = true) || it.contains("bundle", ignoreCase = true)
}
if (isReleaseBuild && versionFile.exists()) {
    vCode += 1
    when (bumpType) {
        "release" -> { vMajor += 1; vHotfix = 0; vBeta = 0 }
        "hotfix" -> { vHotfix += 1; vBeta = 0 }
        else -> { vBeta += 1 }
    }
    versionProps["versionCode"] = vCode.toString()
    versionProps["major"] = vMajor.toString()
    versionProps["hotfix"] = vHotfix.toString()
    versionProps["beta"] = vBeta.toString()
    versionFile.outputStream().use { versionProps.store(it, "Auto-updated by Gradle release build") }
}

val computedVersionName = when {
    vBeta > 0 -> "v$vMajor.$vHotfix.$vBeta"
    vHotfix > 0 -> "v$vMajor.$vHotfix"
    else -> "v$vMajor"
}

// ---------------------------------------------------------------------------
// Release Keystore (PKCS12, RSA-4096) — NEVER uses Android debug key!
// ---------------------------------------------------------------------------
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) FileInputStream(keystorePropsFile).use { load(it) }
}
val certShaFile = rootProject.file("keystore/cert_sha256.txt")
val expectedCertSha256 = if (certShaFile.exists()) {
    certShaFile.readText().substringAfter("CERT_SHA256=", "").trim()
} else ""

android {
    namespace = "com.raceoftheworlds.game"
    compileSdk = 35
    ndkVersion = "26.3.11579264"

    defaultConfig {
        applicationId = "com.raceoftheworlds.game"
        minSdk = 26 // Android 8.0+
        targetSdk = 35
        versionCode = vCode
        versionName = computedVersionName

        buildConfigField("String", "EXPECTED_CERT_SHA256", "\"$expectedCertSha256\"")
        buildConfigField("String", "GAME_VERSION_TAG", "\"$computedVersionName\"")

        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17", "-O2", "-fvisibility=hidden", "-fno-exceptions", "-fno-rtti")
                arguments += listOf("-DANDROID_STL=c++_static")
            }
        }
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    signingConfigs {
        create("release") {
            if (keystorePropsFile.exists()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "NONE"
            }
        }
        debug {
            // Also sign debug with our custom release keystore so we never depend on Android debug key
            if (keystorePropsFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = false
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.5")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Google Play Games Services v2 (auto sign-in, achievements, leaderboards)
    implementation("com.google.android.gms:play-services-games-v2:20.1.2")
    // Credential Manager for standard Google Sign-In fallback (devices without Play Games)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    // Secure encrypted local preferences
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    // Hardware-accelerated offline WebGL asset loader
    implementation("androidx.webkit:webkit:1.12.1")
    // HTTP client for real Firebase Auth & Firestore REST sync
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
