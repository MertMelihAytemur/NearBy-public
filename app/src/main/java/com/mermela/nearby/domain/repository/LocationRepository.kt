package com.mermela.nearby.domain.repository

import com.mermela.nearby.domain.model.LatLng
import kotlinx.coroutines.flow.Flow

/**
 * Repository for GPS location services.
 * Handles device location access, permissions, and distance calculations.
 */
interface LocationRepository {
    
    /**
     * Get the current device location using high accuracy.
     */
    suspend fun getCurrentLocation(): Result<LatLng>
    
    /**
     * Get the last known location (may be stale).
     */
    suspend fun getLastKnownLocation(): Result<LatLng?>
    
    /**
     * Observe location updates as a Flow.
     */
    fun observeLocation(): Flow<LatLng>
    
    /**
     * Check if location permission is granted.
     */
    fun hasLocationPermission(): Boolean
    
    /**
     * Check if location services are enabled on the device.
     */
    suspend fun isLocationEnabled(): Boolean
    
    /**
     * Calculate distance between two points in meters.
     */
    fun calculateDistance(from: LatLng, to: LatLng): Float
    
    /**
     * Get address string from coordinates using Geocoder.
     */
    suspend fun getAddressFromLocation(latLng: LatLng): Result<String?>

    /**
     * Get structured address from coordinates (country, city, district, full name).
     */
    suspend fun getDetailedAddress(latLng: LatLng): Result<GeocodedAddress?>
    
    /**
     * Get the default location (Istanbul) when no location is available.
     */
    fun getDefaultLocation(): LatLng
}

data class GeocodedAddress(
    val fullName: String,
    val country: String?,
    /**
     * ISO 3166-1 alpha-2 country code populated from
     * `android.location.Address.countryCode`. Used by the Keşfet feed
     * to scope its DB lookups when the user moves between countries
     * (e.g. pin moved from Istanbul → Berlin → "DE").
     */
    val countryCode: String?,
    val city: String?,
    val district: String?,
    val subDistrict: String?,
    val thoroughfare: String?
)
