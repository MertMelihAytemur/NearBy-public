package com.mermela.nearby

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.google.android.gms.ads.MobileAds
import com.mapbox.common.MapboxOptions
import com.mermela.nearby.core.notification.NearByFirebaseMessagingService
import com.mermela.nearby.domain.model.SubscriptionConstants
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

/**
 * Application class for NearBy app.
 * Initializes Hilt dependency injection, Timber logging, and Google Places SDK.
 */
@HiltAndroidApp
class NearByApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(250L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
            Purchases.logLevel = LogLevel.DEBUG
        }

        MapboxOptions.accessToken = BuildConfig.MAPBOX_ACCESS_TOKEN

        Purchases.configure(
            PurchasesConfiguration.Builder(this, SubscriptionConstants.REVENUECAT_API_KEY)
                .build()
        )

        MobileAds.initialize(this) { initStatus ->
            Timber.d("AdMob SDK initialized: $initStatus")
        }

        NearByFirebaseMessagingService.createNotificationChannels(this)
    }
}
