package com.mermela.nearby.data.trips

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class FromDiscoveryRequestDto(
    @SerialName("totalDays") val totalDays: Int,
    @SerialName("pace") val pace: String? = null,
    @SerialName("weave") val weave: Boolean = false,
    @SerialName("excludePlaceIds") val excludePlaceIds: List<String> = emptyList(),
)

@Serializable
data class FromRoamRequestDto(
    @SerialName("totalDays") val totalDays: Int,
    @SerialName("title") val title: String,
    @SerialName("pace") val pace: String? = null,
    @SerialName("weave") val weave: Boolean = false,
    @SerialName("excludePlaceIds") val excludePlaceIds: List<String> = emptyList(),
)

interface AssistantTripApi {

    @GET("/v2/assistant/trips")
    suspend fun list(): TripListResponseDto

    @GET("/v2/assistant/trips/{id}")
    suspend fun get(@Path("id") id: String): AssistantTripDto

    @DELETE("/v2/assistant/trips/{id}")
    suspend fun delete(@Path("id") id: String)

    @Headers("X-Long-Operation: true")
    @POST("/v2/assistant/trips/from-discovery/{discoveryId}/preview")
    suspend fun previewFromDiscovery(
        @Path("discoveryId") discoveryId: String,
        @Body body: FromDiscoveryRequestDto,
    ): TripPreviewResponseDto

    @Headers("X-Long-Operation: true")
    @POST("/v2/assistant/trips/from-roam/{sessionId}/preview")
    suspend fun previewFromRoam(
        @Path("sessionId") sessionId: String,
        @Body body: FromRoamRequestDto,
    ): TripPreviewResponseDto

    @Headers("X-Long-Operation: true")
    @POST("/v2/assistant/trips/from-discovery/{discoveryId}/create-v2")
    suspend fun createV2FromDiscovery(
        @Path("discoveryId") discoveryId: String,
        @Body body: FromDiscoveryRequestDto,
    ): TripCreateV2ResponseDto

    @Headers("X-Long-Operation: true")
    @POST("/v2/assistant/trips/from-roam/{sessionId}/create-v2")
    suspend fun createV2FromRoam(
        @Path("sessionId") sessionId: String,
        @Body body: FromRoamRequestDto,
    ): TripCreateV2ResponseDto

    @PATCH("/v2/assistant/trips/{id}")
    suspend fun patch(
        @Path("id") id: String,
        @Body body: TripPatchRequestDto,
    ): AssistantTripDto

    @POST("/v2/assistant/trips/{id}/start")
    suspend fun start(
        @Path("id") id: String,
        @Body body: TripStartRequestDto,
    ): AssistantTripDto

    @POST("/v2/assistant/trips/{id}/stop")
    suspend fun stop(@Path("id") id: String): AssistantTripDto

    @POST("/v2/assistant/trips/{id}/stops/visited")
    suspend fun setStopVisited(
        @Path("id") id: String,
        @Body body: StopVisitedRequestDto,
    ): AssistantTripDto

    @POST("/v2/assistant/trips/{id}/bookings")
    suspend fun addBooking(
        @Path("id") id: String,
        @Body body: AddBookingRequestDto,
    ): TripBookingDto

    @DELETE("/v2/assistant/trips/{id}/bookings/{bookingId}")
    suspend fun deleteBooking(
        @Path("id") id: String,
        @Path("bookingId") bookingId: String,
    )

    @Headers("X-Long-Operation: true")
    @GET("/v2/assistant/trips/{id}/flights/search")
    suspend fun searchTripFlights(
        @Path("id") id: String,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null,
        @Query("origin") origin: String? = null,
        @Query("dest") dest: String? = null,
    ): okhttp3.ResponseBody

    @Headers("X-Long-Operation: true")
    @GET("/v2/assistant/trips/{id}/hotels/search")
    suspend fun searchTripHotels(
        @Path("id") id: String,
    ): okhttp3.ResponseBody

    @GET("/v2/assistant/airports/countries")
    suspend fun airportCountries(): AirportCountriesResponseDto

    @GET("/v2/assistant/airports")
    suspend fun airportsByCountry(@Query("country") country: String): CountryAirportsResponseDto

    @GET("/v2/assistant/airports/prefill")
    suspend fun airportPrefill(
        @Query("origin") origin: String? = null,
        @Query("dest") dest: String? = null,
        @Query("originCountry") originCountry: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null,
    ): FlightPrefillResponseDto

    @GET("/v2/assistant/trips/{id}/flight-prefill")
    suspend fun flightPrefill(
        @Path("id") id: String,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null,
        @Query("originCountry") originCountry: String? = null,
    ): FlightPrefillResponseDto
}
