import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Read local.properties
val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        load(localPropertiesFile.inputStream())
    }
}

val mapsApiKey: String = localProperties.getProperty("MAPS_API_KEY", "")
val mapboxAccessToken: String = localProperties.getProperty("MAPBOX_ACCESS_TOKEN", "")
val apiBaseUrl: String = localProperties.getProperty("API_BASE_URL", "PLACE_HOLDER")
val usesCleartextTraffic: String = localProperties.getProperty("USES_CLEARTEXT_TRAFFIC", "false")
val debugRevenueCatApiKey: String = localProperties.getProperty("REVENUECAT_API_KEY_DEBUG", "PLACE_HOLDER")
val releaseRevenueCatApiKey: String = localProperties.getProperty("REVENUECAT_API_KEY_RELEASE", "PLACE_HOLDER")
val releaseKeystorePath = optionalProp("RELEASE_KEYSTORE_PATH")
val releaseStorePassword = optionalProp("RELEASE_STORE_PASSWORD")
val releaseKeyAlias = optionalProp("RELEASE_KEY_ALIAS")
val releaseKeyPassword = optionalProp("RELEASE_KEY_PASSWORD")
val hasReleaseSigning = listOf(
    releaseKeystorePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.mermela.nearby"
    compileSdk = 36

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = file(releaseKeystorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    lint {
        checkReleaseBuilds = true
        abortOnError = true
    }

    defaultConfig {
        applicationId = "com.mermela.nearby"
        minSdk = 26
        targetSdk = 36
        versionCode = 44
        versionName = "1.5.1.5"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        manifestPlaceholders["USES_CLEARTEXT_TRAFFIC"] = usesCleartextTraffic
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "MAPBOX_ACCESS_TOKEN", "\"$mapboxAccessToken\"")
    }


    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            buildConfigField("String", "REVENUECAT_API_KEY", "\"$releaseRevenueCatApiKey\"")
        }
        debug {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = true
            buildConfigField("String", "REVENUECAT_API_KEY", "\"$debugRevenueCatApiKey\"")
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

    // Ship every language in the base APK instead of per-language App Bundle
    // splits. The in-app language switcher overrides the locale at runtime, so
    // a device must have ALL translations available — with language splits on,
    // Play only installs the device's system language and every other in-app
    // choice falls back to English.
    bundle {
        language {
            enableSplit = false
        }
    }

    room {
        schemaDirectory("$projectDir/schemas")
    }
}

dependencies {
    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    
    // Compose BOM
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    
    // Navigation
    implementation(libs.androidx.navigation.compose)
    
    // Hilt Dependency Injection
    implementation(libs.hilt.android)
    implementation(libs.androidx.material3)
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.navigation.compose)
    
    // Room Database
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    
    // DataStore Preferences
    implementation(libs.datastore.preferences)
    
    // Retrofit + OkHttp for networking (used for Places HTTP API if needed)
    implementation(libs.retrofit)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    
    // Kotlinx Serialization
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.kotlinx.serialization)
    
    // Coil for image loading
    implementation(libs.coil.compose)
    
    // Timber for logging
    implementation(libs.timber)
    
    // Google Maps
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)
    implementation(libs.play.services.auth)
    implementation(libs.maps.compose)
    implementation(libs.maps.compose.utils)

    // Mapbox (assistant globe map)
    implementation(libs.mapbox.android)
    implementation(libs.mapbox.compose)

    // Google Maps 3D SDK (photorealistic "Explore in 3D" — premium trip preview)
    implementation(libs.play.services.maps3d)

    
    // Accompanist for permissions
    implementation(libs.accompanist.permissions)
    
    // Splash Screen
    implementation(libs.splash.screen)
    
    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    
    // Reorderable (drag and drop)
    implementation(libs.reorderable)

    // Haze (Glassmorphism)
    implementation(libs.haze)
    
    // CameraX (Camera capture for Visual Search)
    implementation(libs.camerax.core)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    
    // Lottie (Animations)
    implementation(libs.lottie.compose)
    
    // Konfetti (Celebration animations)
    implementation(libs.konfetti.compose)
    
    // RevenueCat (Subscriptions & Paywall)
    implementation(libs.revenuecat.purchases)
    
    // Media3 ExoPlayer (Video playback)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    
    // Google Mobile Ads (AdMob)
    implementation(libs.play.services.ads)

    // Google Play In-App Review
    implementation(libs.play.review)

    // Firebase (FCM Push Notifications)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    
    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

fun prop(key: String): String {
    return optionalProp(key)
        ?: error("Missing property: $key. Add it to local.properties or gradle.properties")
}

fun optionalProp(key: String): String? {
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        val props = Properties()
        FileInputStream(localPropsFile).use { stream -> props.load(stream) }
        val value = props.getProperty(key)
        if (value != null) return value
    }
    return project.findProperty(key)?.toString()
}
