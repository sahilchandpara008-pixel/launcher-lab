import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

// ---------------------------------------------------------------------------
// Configuration comes from gradle.properties, ~/.gradle/gradle.properties or
// environment variables (GitHub Actions secrets). Secrets are never committed.
// ---------------------------------------------------------------------------
fun config(name: String, fallback: String = ""): String {
    val fromGradle = (project.findProperty(name) as String?)?.trim()
    if (!fromGradle.isNullOrEmpty()) return fromGradle
    val fromEnv = System.getenv(name)?.trim()
    return if (fromEnv.isNullOrEmpty()) fallback else fromEnv
}
fun quoted(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Google's published TEST ad units. Debug builds always use these.
val testNative = if (providers.gradleProperty("testNativeVideo").orNull == "true")
    "ca-app-pub-3940256099942544/1044960115" else "ca-app-pub-3940256099942544/2247696110"
val testInterstitial = "ca-app-pub-3940256099942544/1033173712"
val testRewarded = "ca-app-pub-3940256099942544/5224354917"

val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val releaseStoreFile = keystoreProps.getProperty("storeFile") ?: config("RELEASE_STORE_FILE")
val hasReleaseKey = releaseStoreFile.isNotEmpty() && rootProject.file(releaseStoreFile).exists()

val metaToken = config("META_CLIENT_TOKEN")
val reelHomeAppId = "2341938849713677"
val metaId = config("META_APP_ID", if (metaToken.isEmpty()) "" else reelHomeAppId)
val preview = providers.gradleProperty("reelhomePreview").orNull == "true"
require(preview || (metaId.isEmpty() && metaToken.isEmpty()) ||
    (metaId == reelHomeAppId && metaToken.matches(Regex("[a-zA-Z0-9_-]{16,128}")))) {
    "Use the verified Reel Home app ID and Android client token, or leave both unset."
}
val enableMeta = metaId.isNotEmpty() && !preview

android {
    // Compile the real adapter in CI even when production credentials aren't available.
    sourceSets.getByName("debug").java.srcDir("src/measurement/java")
    sourceSets.getByName("release").java.srcDir(if (enableMeta) "src/measurement/java" else "src/noMeasurement/java")
    namespace = "com.reelhome.app"
    compileSdk = 36
    ndkVersion = "25.2.9519653"
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    // App CMake outputs precede stripped transitive AAR copies. Verify each build ID in CI.
    packaging.jniLibs.pickFirsts += setOf(
        "**/libandroidx.graphics.path.so", "**/libdatastore_shared_counter.so"
    )

    defaultConfig {
        applicationId = "com.reelhome.app"
        minSdk = 26
        externalNativeBuild.cmake.arguments += "-DANDROID_STL=c++_static"
        targetSdk = 36
        versionCode = 22
        versionName = "2.5.4"

        manifestPlaceholders["appLabel"] = "@string/app_name"
        manifestPlaceholders["admobAppId"] = config("ADMOB_APP_ID", "ca-app-pub-3940256099942544~3347511713")

        // The app talks to our Cloudflare Worker (backend/tmdb-proxy), which works on networks that
        // block TMDB and keeps the key off the phone. Set TMDB_PROXY_URL to "" to call TMDB directly.
        val tmdbProxy = providers.gradleProperty("TMDB_PROXY_URL")
            .orElse(providers.environmentVariable("TMDB_PROXY_URL"))
            .getOrElse("https://reelhome-api.help-raxmon.workers.dev/").trim()
        buildConfigField("String", "TMDB_PROXY_URL", quoted(tmdbProxy))
        buildConfigField("String", "TMDB_API_KEY", quoted(if (tmdbProxy.isBlank()) config("TMDB_API_KEY") else ""))
        buildConfigField("String", "PRIVACY_POLICY_URL", quoted(config("PRIVACY_POLICY_URL", "https://reelhome-delta.vercel.app/privacy/")))
        buildConfigField("String", "ADMOB_TEST_DEVICE_ID", quoted(config("ADMOB_TEST_DEVICE_ID")))

        buildConfigField("String", "META_APP_ID", quoted(""))
        buildConfigField("String", "META_CLIENT_TOKEN", quoted(""))
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKey) {
                storeFile = rootProject.file(releaseStoreFile)
                storePassword = keystoreProps.getProperty("storePassword") ?: config("RELEASE_STORE_PASSWORD")
                keyAlias = keystoreProps.getProperty("keyAlias") ?: config("RELEASE_KEY_ALIAS")
                keyPassword = keystoreProps.getProperty("keyPassword") ?: config("RELEASE_KEY_PASSWORD")
            }
        }
    }

    val previewCatalog = providers.gradleProperty("reelhomePreview").orNull == "true"
    buildTypes {
        configureEach {
            if (previewCatalog) {
                // Keep the sample library, preferences and launcher separate from the real app.
                manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
                applicationIdSuffix = ".preview"
                manifestPlaceholders["appLabel"] = "ReelHome Preview"
                versionNameSuffix = "-preview"
                buildConfigField("String", "TMDB_PROXY_URL", quoted(""))
                buildConfigField("String", "TMDB_API_KEY", quoted(""))
            }
        }
        debug {
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "AD_UNIT_NATIVE", quoted(testNative))
            buildConfigField("String", "AD_UNIT_NATIVE_SEARCH", quoted(testNative))
            buildConfigField("String", "AD_UNIT_NATIVE_DETAILS", quoted(testNative))
            buildConfigField("String", "AD_UNIT_INTERSTITIAL", quoted(testInterstitial))
            buildConfigField("String", "AD_UNIT_REWARDED", quoted(testRewarded))
        }
        release {
            if (enableMeta) {
                buildConfigField("String", "META_APP_ID", quoted(metaId))
                buildConfigField("String", "META_CLIENT_TOKEN", quoted(metaToken))
            }
            // R8 shrinks and obfuscates the release build. Its mapping.txt goes into the AAB
            // (and the build artifacts) so Play can deobfuscate crash reports.
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Bundle native debug symbols (when available from dependencies) for Play's crash reports.
            ndk { debugSymbolLevel = "FULL" }
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
            buildConfigField("String", "AD_UNIT_NATIVE", quoted(if (previewCatalog) testNative else config("ADMOB_NATIVE_ID", testNative)))
            buildConfigField("String", "AD_UNIT_NATIVE_SEARCH", quoted(if (previewCatalog) testNative else config("ADMOB_NATIVE_SEARCH_ID")))
            buildConfigField("String", "AD_UNIT_NATIVE_DETAILS", quoted(if (previewCatalog) testNative else config("ADMOB_NATIVE_DETAILS_ID")))
            buildConfigField("String", "AD_UNIT_INTERSTITIAL", quoted(if (previewCatalog) testInterstitial else config("ADMOB_INTERSTITIAL_ID", testInterstitial)))
            buildConfigField("String", "AD_UNIT_REWARDED", quoted(if (previewCatalog) testRewarded else config("ADMOB_REWARDED_ID", testRewarded)))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// Room schema export is off (exportSchema = false): debug and release KSP runs used to write the
// same schema file at once and could read it back empty.

dependencies {
    val metaCore = "com.facebook.android:facebook-core:18.1.3"
    debugImplementation(metaCore)
    if (enableMeta) releaseImplementation(metaCore)
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.browser:browser:1.8.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("com.google.dagger:hilt-android:2.56.2")
    ksp("com.google.dagger:hilt-android-compiler:2.56.2")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")
    implementation("androidx.hilt:hilt-work:1.2.0")
    ksp("androidx.hilt:hilt-compiler:1.2.0")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Network
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Local database
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Images, paging, background work
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.paging:paging-runtime-ktx:3.3.5")
    implementation("androidx.paging:paging-compose:3.3.5")
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Monetisation
    implementation("com.android.installreferrer:installreferrer:2.2")
    implementation("com.google.android.gms:play-services-ads:24.9.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
