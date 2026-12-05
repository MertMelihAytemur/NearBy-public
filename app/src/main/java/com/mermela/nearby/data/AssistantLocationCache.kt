package com.mermela.nearby.data

import android.content.Context
import com.mermela.nearby.domain.model.LatLng
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tiny SharedPreferences-backed cache for the last resolved user
 * location. Lets the assistant surface paint the map at the user's
 * actual region the very first frame after launch — without it the
 * camera flashes Istanbul while the device location request is
 * round-tripping.
 *
 * Pattern matches the rest of the codebase: hold a private
 * `SharedPreferences` and expose typed read/write. No DataStore /
 * Hilt module needed — keeps the dependency surface narrow.
 *
 * Stored entries:
 *   lat, lng  → last known device coordinates (Float; SharedPreferences
 *               has no Double, so we round-trip via Float.toDouble().
 *               ~10cm of GPS precision lost, irrelevant for camera
 *               framing.)
 *   city      → reverse-geocoded city label (nullable; null when the
 *               geocoder failed or wasn't called).
 *
 * The cache survives app kills but not uninstalls. Cleared user data
 * resets it.
 */
@Singleton
class AssistantLocationCache @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Returns the cached lat/lng, or null if none was ever written. */
    fun read(): LatLng? {
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LNG)) return null
        val lat = prefs.getFloat(KEY_LAT, Float.NaN)
        val lng = prefs.getFloat(KEY_LNG, Float.NaN)
        if (lat.isNaN() || lng.isNaN()) return null
        return LatLng(lat.toDouble(), lng.toDouble())
    }

    /** Returns the cached city label, or null. */
    fun readCity(): String? = prefs.getString(KEY_CITY, null)

    /**
     * True if the cached location came from an explicit user pick
     * (top-bar search or location sheet) rather than GPS. The next
     * GPS refresh skips overwriting when this flag is set, so the
     * user's manual choice survives across app restarts until they
     * tap "use current location".
     */
    fun isManualPick(): Boolean = prefs.getBoolean(KEY_MANUAL, false)

    /** Persists the given location. Use null `city` to leave the city untouched. */
    fun write(latLng: LatLng, city: String? = null, manual: Boolean = false) {
        prefs.edit().apply {
            putFloat(KEY_LAT, latLng.latitude.toFloat())
            putFloat(KEY_LNG, latLng.longitude.toFloat())
            if (city != null) putString(KEY_CITY, city)
            putBoolean(KEY_MANUAL, manual)
            apply()
        }
    }

    /** Drops the manual-pick flag so the next refresh can overwrite. */
    fun clearManualPick() {
        prefs.edit().putBoolean(KEY_MANUAL, false).apply()
    }

    private companion object {
        const val PREFS_NAME = "assistant_location_cache"
        const val KEY_LAT = "lat"
        const val KEY_LNG = "lng"
        const val KEY_CITY = "city"
        const val KEY_MANUAL = "manual_pick"
    }
}
