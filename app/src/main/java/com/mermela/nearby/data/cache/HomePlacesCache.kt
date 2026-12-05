package com.mermela.nearby.data.cache

import android.content.Context
import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.domain.model.Place
import com.mermela.nearby.domain.model.PlaceCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight file-based cache for Home screen category places.
 * Stores JSON on disk so Home loads instantly on app restart
 * without making API calls. Stale-while-revalidate pattern:
 * show cached data immediately, refresh in background.
 *
 * Cache TTL: 1 hour (after that, data is still shown but marked stale).
 */
@Singleton
class HomePlacesCache @Inject constructor(
    @ApplicationContext private val context: Context,
    private val crashReporter: CrashReporter
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val cacheFile = File(context.cacheDir, "home_places_cache.json")
    
    companion object {
        private const val CACHE_TTL_MS = 60 * 60 * 1000L // 1 hour
        private const val CACHE_VERSION = 6 // v6: dropped radius from key; server handles radius implicitly.
    }

    @Serializable
    private data class CacheEntry(
        val timestamp: Long,
        val latitude: Double,
        val longitude: Double,
        val categories: Map<String, List<Place>>,
        val version: Int = 1
    )

    /**
     * Get cached category places if available and not too old.
     * Returns null if no cache or cache is from a different location (>1km away).
     */
    suspend fun getCached(
        latitude: Double,
        longitude: Double
    ): Map<PlaceCategory, List<Place>>? = withContext(Dispatchers.IO) {
        try {
            if (!cacheFile.exists()) return@withContext null

            val entry = json.decodeFromString<CacheEntry>(cacheFile.readText())

            if (entry.version < CACHE_VERSION) {
                Timber.d("HomePlacesCache: Cache version outdated (${entry.version} < $CACHE_VERSION), invalidating")
                cacheFile.delete()
                return@withContext null
            }

            // Check if location is close enough (within ~1km)
            val latDiff = Math.abs(entry.latitude - latitude)
            val lngDiff = Math.abs(entry.longitude - longitude)
            if (latDiff > 0.01 || lngDiff > 0.01) {
                Timber.d("HomePlacesCache: Location changed, cache invalidated")
                return@withContext null
            }

            // Parse categories back to PlaceCategory enum
            val result = mutableMapOf<PlaceCategory, List<Place>>()
            entry.categories.forEach { (key, places) ->
                try {
                    val category = PlaceCategory.valueOf(key)
                    result[category] = places
                } catch (_: Exception) { }
            }

            if (result.isEmpty()) return@withContext null

            Timber.d("HomePlacesCache: Loaded ${result.size} categories from cache")
            result
        } catch (e: Exception) {
            Timber.w(e, "HomePlacesCache: Failed to read cache")
            crashReporter.recordHandledException(
                throwable = e,
                source = "HomePlacesCache.getCached"
            )
            null
        }
    }

    /**
     * Check if cache is still fresh (within TTL).
     */
    suspend fun isFresh(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!cacheFile.exists()) return@withContext false
            val entry = json.decodeFromString<CacheEntry>(cacheFile.readText())
            System.currentTimeMillis() - entry.timestamp < CACHE_TTL_MS
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Save category places to cache.
     */
    suspend fun save(
        latitude: Double,
        longitude: Double,
        categoryPlaces: Map<PlaceCategory, List<Place>>
    ) = withContext(Dispatchers.IO) {
        try {
            val categories = categoryPlaces.mapKeys { it.key.name }
            val entry = CacheEntry(
                timestamp = System.currentTimeMillis(),
                latitude = latitude,
                longitude = longitude,
                categories = categories,
                version = CACHE_VERSION
            )
            cacheFile.writeText(json.encodeToString(entry))
            Timber.d("HomePlacesCache: Saved ${categoryPlaces.size} categories to cache")
        } catch (e: Exception) {
            Timber.w(e, "HomePlacesCache: Failed to write cache")
            crashReporter.recordHandledException(
                throwable = e,
                source = "HomePlacesCache.save"
            )
        }
    }

    /**
     * Clear the cache.
     */
    suspend fun clear() = withContext(Dispatchers.IO) {
        cacheFile.delete()
    }
}
