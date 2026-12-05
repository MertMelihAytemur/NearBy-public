package com.mermela.nearby.domain.repository

import com.mermela.nearby.domain.model.Event
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.model.Place
import com.mermela.nearby.domain.model.SearchFilters
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Repository interface for Places operations.
 * Abstracts the data source (Google Places SDK or HTTP API).
 */
interface PlacesRepository {

    /**
     * Emits true when server indicates free user should see an ad.
     * ViewModels observe this to trigger interstitial ads.
     */
    val showAdsEvent: SharedFlow<Boolean>
    
    suspend fun searchPlacesPaged(
        query: String,
        location: LatLng? = null,
        radiusMeters: Int? = null,
        filters: SearchFilters = SearchFilters(),
        page: Int = 1,
        pageSize: Int = 20
    ): Result<PagedPlacesResult>

    /**
     * Search for nearby places based on query and location.
     */
    suspend fun searchPlaces(
        query: String,
        location: LatLng? = null,
        radiusMeters: Int? = null,
        filters: SearchFilters = SearchFilters()
    ): Result<List<Place>>
    
    suspend fun searchPlacesByTypePaged(
        placeType: String,
        location: LatLng,
        filters: SearchFilters = SearchFilters(),
        page: Int = 1,
        pageSize: Int = 20,
        forceRefresh: Boolean = false
    ): Result<PagedPlacesResult>

    /**
     * Search for nearby places by category/type.
     */
    suspend fun searchPlacesByType(
        placeType: String,
        location: LatLng,
        filters: SearchFilters = SearchFilters()
    ): Result<List<Place>>

    /**
     * Batch search for nearby places by multiple types in a single request.
     * Returns results grouped by place type.
     */
    suspend fun searchPlacesByTypesBatch(
        placeTypes: List<String>,
        location: LatLng,
        filters: SearchFilters = SearchFilters(),
        maxResultsPerType: Int = 10,
        forceRefresh: Boolean = false,
        personalize: Boolean = false,
    ): Result<Map<String, List<Place>>>
    
    /**
     * Get detailed information for a specific place.
     */
    suspend fun getPlaceDetails(placeId: String): Result<Place>
    
    /**
     * Get autocomplete suggestions for a query.
     */
    suspend fun getAutocompleteSuggestions(
        query: String,
        location: LatLng?,
        radiusMeters: Int = 50000
    ): Result<List<AutocompletePrediction>>
    
    /**
     * Get coordinates for a place ID (useful for location-based search).
     */
    suspend fun getPlaceCoordinates(placeId: String): Result<LatLng>
    
    /**
     * Get photo URL for a place photo reference.
     */
    fun getPhotoUrl(photoReference: String, maxWidth: Int = 400): String
    
    /**
     * Get resolved photo URI for a place photo reference.
     * Uses FetchResolvedPhotoUriRequest internally.
     */
    suspend fun getResolvedPhotoUri(
        photoReference: String,
        maxWidth: Int = 500,
        maxHeight: Int = 300
    ): Result<String>

    /**
     * Chat with AI assistant about a specific place.
     */
    suspend fun chatWithAi(
        placeId: String,
        message: String,
        history: List<AiChatMessage> = emptyList()
    ): Result<String>

    /**
     * Get events for a city.
     */
    suspend fun getEvents(
        city: String,
        start: Int? = null
    ): Result<List<Event>>
}

@Serializable
data class PagedPlacesResult(
    val places: List<Place>,
    val page: Int,
    val pageSize: Int,
    val hasMore: Boolean,
    val totalCount: Int
)

/**
 * Domain-level AI chat message for history.
 */
@Serializable
data class AiChatMessage(
    val role: String, // "user" or "model"
    val content: String
)

/**
 * Autocomplete prediction result.
 */
@Serializable
data class AutocompletePrediction(
    @SerialName("placeId") val placeId: String,
    @SerialName("primaryText") val primaryText: String,
    @SerialName("secondaryText") val secondaryText: String,
    @SerialName("fullText") val fullText: String,
    @SerialName("types") val types: List<String> = emptyList(),
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null
)
