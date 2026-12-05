# =============================================================================
# NearBy Release ProGuard / R8 Rules
# =============================================================================

# -----------------------------------------------------------------------------
# Kotlin
# -----------------------------------------------------------------------------
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, Exception
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault

# Kotlin metadata (reflection, serialization)
-keepattributes Signature
-dontwarn kotlin.**
-keep class kotlin.Metadata { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class * extends kotlinx.coroutines.CoroutineExceptionHandler {
    <fields>;
}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**
-dontwarn org.jetbrains.kotlinx.coroutines.**

# -----------------------------------------------------------------------------
# Kotlinx Serialization (Retrofit + API DTOs)
# -----------------------------------------------------------------------------
-keepclassmembernames class kotlinx.serialization.json.** {
    *** serializer(...);
}
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *** companion;
    @kotlinx.serialization.Serializable *** $$serializer;
}
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable *** serializer(...);
}
-keep,includedescriptorclasses class com.mermela.nearby.**$$serializer { *; }
-keepclassmembers class com.mermela.nearby.data.remote.dto.** {
    <fields>;
}

# -----------------------------------------------------------------------------
# Room
# -----------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-keep class * implements androidx.room.RoomDatabase$Callback { *; }
-dontwarn androidx.room.paging.**

# -----------------------------------------------------------------------------
# Hilt / Dagger
# -----------------------------------------------------------------------------
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep class * extends dagger.hilt.android.HiltApplication { *; }

# -----------------------------------------------------------------------------
# Retrofit / OkHttp
# -----------------------------------------------------------------------------
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep class retrofit2.** { *; }
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions*
-dontwarn okhttp3.**
-dontwarn okio.**

# OkHttp: keep our interceptors / authenticator by name if needed
-keep class com.mermela.nearby.data.remote.interceptors.** { *; }

# -----------------------------------------------------------------------------
# Google Maps & Play Services
# -----------------------------------------------------------------------------
-keep class com.google.android.gms.maps.** { *; }
-keep interface com.google.android.gms.maps.** { *; }
-keep class com.google.android.libraries.places.** { *; }
-keep interface com.google.android.libraries.places.** { *; }
-dontwarn com.google.maps.android.**

# -----------------------------------------------------------------------------
# Jetpack Compose Navigation (type-safe routes)
# -----------------------------------------------------------------------------
-keep @kotlinx.serialization.Serializable class com.mermela.nearby.ui.navigation.** { *; }
-keepclassmembers class com.mermela.nearby.ui.navigation.** {
    <fields>;
}

# -----------------------------------------------------------------------------
# DataStore
# -----------------------------------------------------------------------------
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# -----------------------------------------------------------------------------
# Coil
# -----------------------------------------------------------------------------
-keep class coil.** { *; }
-dontwarn coil.**

# -----------------------------------------------------------------------------
# Lottie
# -----------------------------------------------------------------------------
-keep class com.airbnb.lottie.** { *; }
-dontwarn com.airbnb.lottie.**

# -----------------------------------------------------------------------------
# Konfetti
# -----------------------------------------------------------------------------
-keep class nl.dionsegijn.konfetti.** { *; }
-dontwarn nl.dionsegijn.konfetti.**

# -----------------------------------------------------------------------------
# CameraX
# -----------------------------------------------------------------------------
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# -----------------------------------------------------------------------------
# Timber (release'te log tree'ler kaldırılabilir; crash raporları için isimleri koru)
# -----------------------------------------------------------------------------
-keep class timber.log.** { *; }
-keep class * extends timber.log.Timber$Tree { *; }

# -----------------------------------------------------------------------------
# RevenueCat
# -----------------------------------------------------------------------------
-keep class com.revenuecat.purchases.** { *; }
-dontwarn com.revenuecat.purchases.**

# -----------------------------------------------------------------------------
# BuildConfig & Application
# -----------------------------------------------------------------------------
-keep class com.mermela.nearby.BuildConfig { *; }
-keep class com.mermela.nearby.NearByApplication { *; }

# -----------------------------------------------------------------------------
# ProGuard / R8 uyarılarını azalt (gerekirse)
# -----------------------------------------------------------------------------
-dontwarn android.util.Log
-dontwarn java.nio.file.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# -----------------------------------------------------------------------------
# Release hardening — strip debug logging so logcat leaks nothing in release.
# Crash reporting still works (it routes through CrashReporter, not these).
# -----------------------------------------------------------------------------
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static boolean isLoggable(...);
}
-assumenosideeffects class timber.log.Timber {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}
-assumenosideeffects class timber.log.Timber$Tree {
    public *** v(...);
    public *** d(...);
    public *** i(...);
}
