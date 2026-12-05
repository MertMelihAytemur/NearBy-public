package com.mermela.nearby.data.remote.api

import com.mermela.nearby.data.remote.dto.nearby.CitiesResponseDto
import com.mermela.nearby.data.remote.dto.nearby.CountriesResponseDto
import com.mermela.nearby.data.remote.dto.nearby.NearbyApiResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * API service for location-related endpoints (countries and cities).
 * These endpoints are public and don't require authentication.
 */
interface LocationApiService {

    @GET("locations/countries")
    suspend fun getCountries(
        @Query("continent") continent: String? = null
    ): NearbyApiResponse<CountriesResponseDto>

    @GET("locations/countries/{countryCode}/cities")
    suspend fun getCities(
        @Path("countryCode") countryCode: String
    ): NearbyApiResponse<CitiesResponseDto>
}
