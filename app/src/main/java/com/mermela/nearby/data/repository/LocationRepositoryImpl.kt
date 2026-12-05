package com.mermela.nearby.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.domain.model.AppDefaultLocation
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.repository.GeocodedAddress
import com.mermela.nearby.domain.repository.LocationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Implementation of LocationRepository using Fused Location Provider.
 */
@Singleton
class LocationRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fusedLocationClient: FusedLocationProviderClient,
    private val crashReporter: CrashReporter
) : LocationRepository {
    
    override suspend fun getCurrentLocation(): Result<LatLng> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        
        return try {
            val locationRequest = com.google.android.gms.location.CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(30000) // 30 seconds
                .build()
            
            val location = suspendCancellableCoroutine<Location?> { continuation ->
                try {
                    fusedLocationClient.getCurrentLocation(locationRequest, null)
                        .addOnSuccessListener { location ->
                            continuation.resume(location)
                        }
                        .addOnFailureListener { exception ->
                            Timber.e(exception, "Failed to get current location")
                            crashReporter.recordHandledException(
                                throwable = exception,
                                source = "LocationRepositoryImpl.getCurrentLocation.currentLocationTask"
                            )
                            continuation.resume(null)
                        }
                } catch (e: SecurityException) {
                    Timber.e(e, "Security exception getting location")
                    crashReporter.recordHandledException(
                        throwable = e,
                        source = "LocationRepositoryImpl.getCurrentLocation.currentLocationTask"
                    )
                    continuation.resume(null)
                }
            }
            
            if (location != null) {
                Result.success(LatLng(location.latitude, location.longitude))
            } else {
                // Fallback to last known location
                val lastKnown = getLastKnownLocation().getOrNull()
                if (lastKnown != null) {
                    Result.success(lastKnown)
                } else {
                    Result.failure(Exception("Unable to get current or last known location"))
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error getting current location")
            crashReporter.recordHandledException(
                throwable = e,
                source = "LocationRepositoryImpl.getCurrentLocation"
            )
            Result.failure(e)
        }
    }
    
    override suspend fun getLastKnownLocation(): Result<LatLng?> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        
        return try {
            val location = fusedLocationClient.lastLocation.await()
            if (location != null) {
                Result.success(LatLng(location.latitude, location.longitude))
            } else {
                Result.success(null)
            }
        } catch (e: SecurityException) {
            Timber.e(e, "Security exception getting last location")
            crashReporter.recordHandledException(
                throwable = e,
                source = "LocationRepositoryImpl.getLastKnownLocation"
            )
            Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error getting last known location")
            crashReporter.recordHandledException(
                throwable = e,
                source = "LocationRepositoryImpl.getLastKnownLocation"
            )
            Result.failure(e)
        }
    }
    
    override fun observeLocation(): Flow<LatLng> = callbackFlow {
        if (!hasLocationPermission()) {
            close(SecurityException("Location permission not granted"))
            return@callbackFlow
        }
        
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000)
            .setMinUpdateDistanceMeters(50f)
            .setMinUpdateIntervalMillis(5000)
            .build()
        
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    trySend(LatLng(location.latitude, location.longitude))
                }
            }
        }
        
        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            Timber.e(e, "Security exception requesting location updates")
            crashReporter.recordHandledException(
                throwable = e,
                source = "LocationRepositoryImpl.observeLocation"
            )
            close(e)
        }
        
        awaitClose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }
    
    override fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    override suspend fun isLocationEnabled(): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
        return locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ||
               locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
    }
    
    override fun calculateDistance(from: LatLng, to: LatLng): Float {
        val results = FloatArray(1)
        Location.distanceBetween(
            from.latitude, from.longitude,
            to.latitude, to.longitude,
            results
        )
        return results[0]
    }

    override suspend fun getAddressFromLocation(latLng: LatLng): Result<String?> {
        return try {
            val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
            
            // For Android 13+ (API 33) we should use the async version, but for simplicity and compatibility 
            // since we are in a coroutine context, we'll use the blocking one which is fine here.
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val locality = address.locality // City
                val subLocality = address.subLocality // District/Neighborhood
                
                val result = when {
                    locality != null && subLocality != null -> "$locality, $subLocality"
                    locality != null -> locality
                    subLocality != null -> subLocality
                    else -> address.thoroughfare ?: "Unknown location"
                }
                Result.success(result)
            } else {
                Result.success(null)
            }
        } catch (e: java.io.IOException) {
            Timber.e(e, "Geocoder IO failure")
            crashReporter.recordHandledException(
                throwable = e,
                source = "LocationRepositoryImpl.getAddressFromLocation"
            )
            Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error getting address from location")
            crashReporter.recordHandledException(
                throwable = e,
                source = "LocationRepositoryImpl.getAddressFromLocation"
            )
            Result.failure(e)
        }
    }

    override suspend fun getDetailedAddress(latLng: LatLng): Result<GeocodedAddress?> {
        return try {
            val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val addr = addresses[0]
                val country = addr.countryName
                val countryCode = addr.countryCode
                val city = addr.adminArea ?: addr.locality
                val district = addr.subAdminArea ?: addr.subLocality
                val subDistrict = addr.subLocality
                val thoroughfare = addr.thoroughfare

                val fullName = listOfNotNull(
                    subDistrict ?: district,
                    city,
                    country
                ).distinct().joinToString(", ").ifBlank { addr.getAddressLine(0) ?: "Unknown" }

                Result.success(
                    GeocodedAddress(
                        fullName = fullName,
                        country = country,
                        countryCode = countryCode,
                        city = city,
                        district = district,
                        subDistrict = subDistrict,
                        thoroughfare = thoroughfare
                    )
                )
            } else {
                Result.success(null)
            }
        } catch (e: java.io.IOException) {
            Timber.e(e, "Geocoder IO failure (detailed)")
            crashReporter.recordHandledException(
                throwable = e,
                source = "LocationRepositoryImpl.getDetailedAddress"
            )
            Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error getting detailed address")
            crashReporter.recordHandledException(
                throwable = e,
                source = "LocationRepositoryImpl.getDetailedAddress"
            )
            Result.failure(e)
        }
    }

    /**
     * Returns Istanbul coordinates as the default location.
     */
    override fun getDefaultLocation(): LatLng {
        return AppDefaultLocation.toLatLng()
    }
}
