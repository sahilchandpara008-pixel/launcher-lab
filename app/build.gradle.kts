import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// ---------------------------------------------------------------------------
// AdMob IDs. Set them in the root gradle.properties file.
// If a value is missing, Google's published TEST ID is used instead.
// ---------------------------------------------------------------------------
fun prop(name: String, fallback: String): String {
    val value = (project.findProperty(name) as String?)?.trim()
    return if (value.isNullOrEmpty()) fallback else value
}

val admobAppId = prop("ADMOB_APP_ID", "ca-app-pub-3940256099942544~3347511713")
val bannerUnit = prop("ADMOB_BANNER_ID", "ca-app-pub-3940256099942544/6300978111")
val interstitialUnit = prop("ADMOB_INTERSTITIAL_ID", "ca-app-pub-3940256099942544/1033173712")
val rewardedUnit = prop("ADMOB_REWARDED_ID", "ca-app-pub-3940256099942544/5224354917")
val testDeviceId = prop("ADMOB_TEST_DEVICE_ID", "")

// ---------------------------------------------------------------------------
// Release signing. Create keystore.properties in the project root (see README).
// Without it, release builds are signed with the debug key so they still install.
// ---------------------------------------------------------------------------
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val hasReleaseKey = keystoreProps.containsKey("storeFile")

android {
    namespace = "com.example.launcherlab"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.launcherlab"
        // RoleManager (the "Set as default home app?" dialog) needs Android 10.
        minSdk = 29
        targetSdk = 34
        versionCode = 2
        versionName = "1.1"

        manifestPlaceholders["admobAppId"] = admobAppId
        resValue("string", "banner_unit", bannerUnit)
        resValue("string", "interstitial_unit", interstitialUnit)
        resValue("string", "rewarded_unit", rewardedUnit)
        resValue("string", "admob_test_device_id", testDeviceId)
    }

    buildFeatures {
        resValues = true
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKey) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (hasReleaseKey) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("com.google.android.material:material:1.12.0")

    // Google Mobile Ads (AdMob)
    implementation("com.google.android.gms:play-services-ads:23.2.0")
}
