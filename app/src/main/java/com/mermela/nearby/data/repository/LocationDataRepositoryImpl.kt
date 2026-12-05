package com.mermela.nearby.data.repository

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.remote.api.LocationApiService
import com.mermela.nearby.data.remote.dto.nearby.CityDto
import com.mermela.nearby.data.remote.dto.nearby.CountryDto
import com.mermela.nearby.domain.model.City
import com.mermela.nearby.domain.model.Country
import com.mermela.nearby.domain.repository.LocationDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of LocationDataRepository with aggressive caching.
 * Uses in-memory cache for instant access after first load.
 */
@Singleton
class LocationDataRepositoryImpl @Inject constructor(
    private val apiService: LocationApiService,
    private val crashReporter: CrashReporter
) : LocationDataRepository {
    
    // In-memory cache for countries (loaded once)
    @Volatile
    private var cachedCountries: List<Country>? = null
    private val countriesMutex = Mutex()
    
    // In-memory cache for cities by country code
    private val cachedCities = ConcurrentHashMap<String, List<City>>()
    private val citiesMutex = Mutex()
    
    override suspend fun getCountries(): Result<List<Country>> = withContext(Dispatchers.IO) {
        // Return from cache if available
        cachedCountries?.let { 
            Timber.d("Returning countries from cache (${it.size} countries)")
            return@withContext Result.success(it) 
        }
        
        countriesMutex.withLock {
            // Double-check after acquiring lock
            cachedCountries?.let { return@withContext Result.success(it) }
            
            try {
                Timber.d("Fetching countries from API...")
                val response = apiService.getCountries()
                
                if (response.success && response.data != null) {
                    val countries = response.data.countries.map { it.toDomain() }
                    cachedCountries = countries
                    Timber.d("Cached ${countries.size} countries")
                    Result.success(countries)
                } else {
                    val error = response.error?.userFacing ?: "Failed to fetch countries"
                    Timber.e("API error: $error")
                    crashReporter.recordHandledException(
                        throwable = IllegalStateException(error),
                        source = "LocationDataRepositoryImpl.getCountries"
                    )
                    Result.failure(Exception(error))
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to fetch countries")
                crashReporter.recordHandledException(
                    throwable = e,
                    source = "LocationDataRepositoryImpl.getCountries"
                )
                Result.failure(e)
            }
        }
    }
    
    override suspend fun getCities(countryCode: String): Result<List<City>> = withContext(Dispatchers.IO) {
        val code = countryCode.uppercase()
        
        // Return from cache if available
        cachedCities[code]?.let { 
            Timber.d("Returning cities for $code from cache (${it.size} cities)")
            return@withContext Result.success(it) 
        }
        
        citiesMutex.withLock {
            // Double-check after acquiring lock
            cachedCities[code]?.let { return@withContext Result.success(it) }
            
            try {
                Timber.d("Fetching cities for $code from API...")
                val response = apiService.getCities(code)
                
                if (response.success && response.data != null) {
                    val cities = response.data.cities.map { it.toDomain() }
                    cachedCities[code] = cities
                    Timber.d("Cached ${cities.size} cities for $code")
                    Result.success(cities)
                } else {
                    val error = response.error?.userFacing ?: "Failed to fetch cities"
                    Timber.e("API error: $error")
                    crashReporter.recordHandledException(
                        throwable = IllegalStateException(error),
                        source = "LocationDataRepositoryImpl.getCities",
                        extras = mapOf("country_code" to code)
                    )
                    Result.failure(Exception(error))
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to fetch cities for $code")
                crashReporter.recordHandledException(
                    throwable = e,
                    source = "LocationDataRepositoryImpl.getCities",
                    extras = mapOf("country_code" to code)
                )
                Result.failure(e)
            }
        }
    }
    
    override suspend fun prefetchCountries() {
        Timber.d("Prefetching countries...")
        getCountries()
    }
    
    override fun getCountryByCode(code: String): Country? {
        return cachedCountries?.find { it.code.equals(code, ignoreCase = true) }
    }
    
    override fun isCountriesCached(): Boolean {
        return cachedCountries != null
    }
    
    // Extension functions for mapping DTOs to domain models
    private fun CountryDto.toDomain(): Country {
        return Country(
            code = code,
            name = name,
            nameLocal = localName ?: name,
            cities = emptyList(), // Cities are loaded separately
            flag = flag
        )
    }
    
    private fun CityDto.toDomain(): City {
        return City(
            name = name,
            nameLocal = localName ?: name,
            latitude = latitude,
            longitude = longitude,
            id = id
        )
    }
}
