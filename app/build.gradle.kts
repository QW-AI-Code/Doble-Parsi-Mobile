import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

/**
 * Release signing (1.3.0): a custom release keystore, never the debug key.
 *
 * Android installs an update over an existing app only when both APKs are signed
 * with the same certificate (or the new one carries a v3 rotation proof from the
 * old one). A release signed with the debug key, or with a key generated on the
 * fly, can therefore never be updated in place. So:
 *
 *   - the release keystore comes from keystore.properties (local builds, git-ignored)
 *     or from environment variables / CI secrets (KEYSTORE_FILE, KEYSTORE_PASSWORD,
 *     KEY_ALIAS, KEY_PASSWORD);
 *   - a release APK/AAB is REFUSED when no keystore is configured - there is no
 *     silent fallback to the debug key any more;
 *   - tests and debug builds work without any keystore.
 *
 * Create the keystore once with scripts/create-keystore.sh (or .ps1) and keep it
 * safe: every future update must be signed with it. See README, "Signed release APK".
 */
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) FileInputStream(keystorePropertiesFile).use { load(it) }
}

fun signingValue(propertyKey: String, envKey: String): String? =
    (keystoreProperties.getProperty(propertyKey) ?: System.getenv(envKey))?.takeIf { it.isNotBlank() }

val keystorePath = signingValue("storeFile", "KEYSTORE_FILE") ?: "release.keystore"
val keystoreFile = rootProject.file(keystorePath)
val releaseStorePassword = signingValue("storePassword", "KEYSTORE_PASSWORD")
val releaseKeyAlias = signingValue("keyAlias", "KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "KEY_PASSWORD")
val hasReleaseKeystore = keystoreFile.exists() &&
    releaseStorePassword != null && releaseKeyAlias != null && releaseKeyPassword != null

/** Tasks that produce a release artifact someone could install. */
val buildsReleaseArtifact = gradle.startParameter.taskNames.any { task ->
    val name = task.substringAfterLast(':').lowercase()
    name.contains("release") && (name.startsWith("assemble") || name.startsWith("bundle") ||
        name.startsWith("package") || name.startsWith("install") || name == "build")
} || gradle.startParameter.taskNames.any { it.substringAfterLast(':') == "build" }

/**
 * `-PdpVerifyOnly=true`: CI compile check of the real release build (R8, resource
 * shrinking, manifest merge) while no keystore exists yet. It produces only
 * app-release-unsigned.apk, which Android cannot install, so it can never be
 * published by mistake.
 */
val verifyOnly = (findProperty("dpVerifyOnly") as String?)?.trim() == "true"

if (buildsReleaseArtifact && !hasReleaseKeystore && !verifyOnly) {
    throw GradleException(
        """
        |No release keystore is configured, so no release APK is built.
        |A release signed with the debug key (or a throw-away key) could never be updated in place.
        |Create one with scripts/create-keystore.sh (Windows: scripts/create-keystore.ps1),
        |then either put it in keystore.properties or set KEYSTORE_FILE, KEYSTORE_PASSWORD,
        |KEY_ALIAS and KEY_PASSWORD. Looked for: ${keystoreFile.path}
        """.trimMargin()
    )
}

val appVersionName = "1.3.0"
val appVersionCode = 10300

android {
    namespace = "com.qwaicode.dobleparsi"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.qwaicode.dobleparsi"
        minSdk = 29
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
        vectorDrawables.useSupportLibrary = true
    }

    /*
     * Why there is only ONE apk now.
     *
     * The three release APKs (arm64-v8a / armeabi-v7a / universal) all weighed
     * exactly 41.8 MB because this app ships zero native libraries: no .so files at
     * all (pure Kotlin + Compose + OkHttp, AAC comes from the platform encoder).
     * ABI splits only strip jniLibs/<abi>, so with nothing to strip every split was
     * a byte-for-byte copy of the universal APK - three identical downloads and a
     * misleading "pick your architecture" table.
     *
     * The honest fix: build one universal APK that runs on every ABI, and cut its
     * real weight with R8 + resource shrinking instead of fake splits.
     */

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = keystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                // v2 + v3: minSdk is 29, so v1 (JAR) signing adds nothing.
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            // The actual size fix: R8 + resource shrinking on a build that used to
            // ship every unused Compose/material icon class untouched.
            isMinifyEnabled = true
            isShrinkResources = true
            // Only ever the release key. Without one the release stays unsigned
            // (enough for unit tests) and packaging is refused above.
            signingConfig = if (hasReleaseKeystore) signingConfigs.getByName("release") else null
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }

    // 1.3.0: JVM unit tests for the pure logic (captions, PCM, ring buffer, model
    // catalogue, reconnect policy, volume key detection). Android stubs return
    // defaults so a stray framework call cannot crash a test.
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
