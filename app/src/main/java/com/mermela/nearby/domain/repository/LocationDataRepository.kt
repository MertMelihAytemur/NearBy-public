package com.mermela.nearby.domain.repository

import com.mermela.nearby.domain.model.City
import com.mermela.nearby.domain.model.Country

/**
 * Repository for location data (countries and cities).
 * Used for manual location selection in the app.
 */
interface LocationDataRepository {
    
    /**
     * Get all available countries.
     * Results are cached in memory for fast access.
     */
    suspend fun getCountries(): Result<List<Country>>
    
    /**
     * Get cities for a specific country.
     * Results are cached in memory for fast access.
     * @param countryCode ISO 3166-1 alpha-2 country code
     */
    suspend fun getCities(countryCode: String): Result<List<City>>
    
    /**
     * Pre-fetch countries data for faster access later.
     * Should be called early in app lifecycle.
     */
    suspend fun prefetchCountries()
    
    /**
     * Get a country by its code from cache.
     * Returns null if not cached.
     */
    fun getCountryByCode(code: String): Country?
    
    /**
     * Check if countries are already cached.
     */
    fun isCountriesCached(): Boolean
}
