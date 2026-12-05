package com.mermela.nearby.data.remote.api

import com.mermela.nearby.data.remote.dto.GoogleDirectionsResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface DirectionsApiService {
    
    @GET("maps/api/directions/json")
    suspend fun getDirections(
        @Query("origin") origin: String,
        @Query("destination") destination: String,
        @Query("waypoints") waypoints: String? = null,
        @Query("mode") mode: String = "driving",
        @Query("optimize") optimize: Boolean = false,
        @Query("key") apiKey: String
    ): GoogleDirectionsResponse
}
