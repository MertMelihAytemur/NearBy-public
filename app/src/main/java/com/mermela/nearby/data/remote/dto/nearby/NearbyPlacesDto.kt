package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Coordinates - matches backend LatLng.
 */
@Serializable
data class NearbyLatLng(
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double
)

/**
 * Business operation status.
 */
@Serializable
enum class NearbyBusinessStatus {
    @SerialName("OPERATIONAL") OPERATIONAL,
    @SerialName("CLOSED_TEMPORARILY") CLOSED_TEMPORARILY,
    @SerialName("CLOSED_PERMANENTLY") CLOSED_PERMANENTLY,
    @SerialName("UNKNOWN") UNKNOWN
}

/**
 * Trust signal the server attaches to every place response (Phase 2). The
 * default and current real-world value is [VERIFIED] — the launch contract
 * silently drops unverified AI suggestions. [AI_SUGGESTED] and [FALLBACK] are
 * declared so the client is ready when the policy softens.
 */
@Serializable
enum class NearbyPlaceConfidence {
    @SerialName("VERIFIED") VERIFIED,
    @SerialName("AI_SUGGESTED") AI_SUGGESTED,
    @SerialName("FALLBACK") FALLBACK
}

/**
 * Place review.
 */
@Serializable
data class NearbyReviewDto(
    @SerialName("authorName") val authorName: String,
    @SerialName("rating") val rating: Int,
    @SerialName("text") val text: String,
    @SerialName("relativeTimeDescription") val relativeTimeDescription: String,
    @SerialName("profilePhotoUrl") val profilePhotoUrl: String? = null
)

/**
 * Place domain model from backend.
 */
@Serializable
data class NearbyPlaceDto(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("address") val address: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("userRatingsTotal") val userRatingsTotal: Int? = null,
    @SerialName("isOpenNow") val isOpenNow: Boolean? = null,
    @SerialName("openingHoursText") val openingHoursText: List<String>? = null,
    @SerialName("photoReferences") val photoReferences: List<String> = emptyList(),
    @SerialName("photoUrls") val photoUrls: List<String> = emptyList(),  // Pre-resolved photo URLs
    @SerialName("phone") val phone: String? = null,
    @SerialName("website") val website: String? = null,
    @SerialName("types") val types: List<String> = emptyList(),
    @SerialName("priceLevel") val priceLevel: Int? = null,
    @SerialName("iconUrl") val iconUrl: String? = null,
    @SerialName("businessStatus") val businessStatus: NearbyBusinessStatus? = null,
    @SerialName("reviews") val reviews: List<NearbyReviewDto> = emptyList(),
    @SerialName("allowsDogs") val allowsDogs: Boolean? = null,
    @SerialName("hasRestroom") val hasRestroom: Boolean? = null,
    @SerialName("wheelchairAccessible") val wheelchairAccessible: Boolean? = null,
    @SerialName("servesVegetarianFood") val servesVegetarianFood: Boolean? = null,
    @SerialName("outdoorSeating") val outdoorSeating: Boolean? = null,
    @SerialName("goodForChildren") val goodForChildren: Boolean? = null,
    @SerialName("isSaved") val isSaved: Boolean = false,
    
    // Tripadvisor enrichment - Full data
    @SerialName("tripadvisorRating") val tripadvisorRating: Double? = null,
    @SerialName("tripadvisorReviewCount") val tripadvisorReviewCount: Int? = null,
    @SerialName("tripadvisorRanking") val tripadvisorRanking: String? = null,
    @SerialName("tripadvisorCuisines") val tripadvisorCuisines: List<String> = emptyList(),
    @SerialName("tripadvisorMealTypes") val tripadvisorMealTypes: List<String> = emptyList(),
    @SerialName("tripadvisorDiningOptions") val tripadvisorDiningOptions: List<String> = emptyList(),
    @SerialName("tripadvisorImages") val tripadvisorImages: List<String> = emptyList(),
    @SerialName("tripadvisorReviewHighlights") val tripadvisorReviewHighlights: List<NearbyTripadvisorReviewHighlightDto> = emptyList(),
    @SerialName("tripadvisorTopReviews") val tripadvisorTopReviews: List<NearbyTripadvisorReviewDto> = emptyList(),
    @SerialName("tripadvisorNearbyRestaurants") val tripadvisorNearbyRestaurants: List<NearbyTripadvisorNearbyItemDto> = emptyList(),
    @SerialName("tripadvisorNearbyAttractions") val tripadvisorNearbyAttractions: List<NearbyTripadvisorNearbyItemDto> = emptyList(),

    @SerialName("confidence") val confidence: NearbyPlaceConfidence = NearbyPlaceConfidence.VERIFIED
)

/**
 * Search filters.
 */
@Serializable
data class RemoteSearchFilters(
    @SerialName("openNow") val openNow: Boolean = false,
    @SerialName("topRated") val topRated: Boolean = false,
    @SerialName("maxDistanceKm") val maxDistanceKm: Double? = null,
    @SerialName("minRating") val minRating: Double? = null
)

/**
 * Text search request.
 */
@Serializable
data class RemotePlaceSearchRequest(
    @SerialName("query") val query: String,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("radiusMeters") val radiusMeters: Int? = null,
    @SerialName("filters") val filters: RemoteSearchFilters = RemoteSearchFilters(),
    @SerialName("maxResultCount") val maxResultCount: Int? = null,
    @SerialName("page") val page: Int = 1
)

/**
 * Nearby search by type request.
 */
@Serializable
data class RemoteNearbySearchRequest(
    @SerialName("placeType") val placeType: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("filters") val filters: RemoteSearchFilters = RemoteSearchFilters(),
    @SerialName("page") val page: Int = 1,
    @SerialName("pageSize") val pageSize: Int? = null,
    @SerialName("forceRefresh") val forceRefresh: Boolean = false
)

/**
 * Autocomplete request.
 */
@Serializable
data class RemoteAutocompleteRequest(
    @SerialName("query") val query: String,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("radiusMeters") val radiusMeters: Int = 50000
)

/**
 * Autocomplete prediction.
 */
@Serializable
data class RemoteAutocompletePrediction(
    @SerialName("placeId") val placeId: String,
    @SerialName("primaryText") val primaryText: String,
    @SerialName("secondaryText") val secondaryText: String,
    @SerialName("fullText") val fullText: String,
    @SerialName("types") val types: List<String> = emptyList(),
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null
)

@Serializable
data class RemotePlacesListResponse(
    @SerialName("places") val places: List<NearbyPlaceDto>,
    @SerialName("page") val page: Int = 1,
    @SerialName("pageSize") val pageSize: Int = places.size,
    @SerialName("hasMore") val hasMore: Boolean = false,
    @SerialName("totalCount") val totalCount: Int = places.size
)

/**
 * Batch nearby search request - multiple place types in one request.
 */
@Serializable
data class RemoteBatchNearbySearchRequest(
    @SerialName("placeTypes") val placeTypes: List<String>,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("filters") val filters: RemoteSearchFilters = RemoteSearchFilters(),
    @SerialName("maxResultsPerType") val maxResultsPerType: Int = 20,
    @SerialName("forceRefresh") val forceRefresh: Boolean = false,
    /**
     * When true (and the request is authenticated), the server reorders both
     * the category groups and the places within each group using the caller's
     * interest profile, saved set, and dismissed set.
     */
    @SerialName("personalize") val personalize: Boolean = false
)

/**
 * Batch nearby search response - results grouped by place type.
 */
@Serializable
data class RemoteBatchNearbySearchResponse(
    @SerialName("results") val results: Map<String, List<NearbyPlaceDto>>
)

@Serializable
data class RemoteAutocompleteResponse(
    @SerialName("predictions") val predictions: List<RemoteAutocompletePrediction>
)

/**
 * Photo request for proxying.
 */
@Serializable
data class PhotoRequest(
    @SerialName("photoReference") val photoReference: String,
    @SerialName("maxWidth") val maxWidth: Int = 500,
    @SerialName("maxHeight") val maxHeight: Int = 300
)

/**
 * Photo response with resolved URI.
 */
@Serializable
data class PhotoResponse(
    @SerialName("photoUri") val photoUri: String
)

/**
 * AI Chat message structure for history.
 */
@Serializable
data class RemoteChatMessage(
    @SerialName("role") val role: String, // "user" or "model"
    @SerialName("content") val content: String
)

/**
 * AI Chat request.
 */
@Serializable
data class RemoteAiChatRequest(
    @SerialName("placeId") val placeId: String,
    @SerialName("message") val message: String,
    @SerialName("history") val history: List<RemoteChatMessage> = emptyList()
)

/**
 * AI Chat response from backend.
 */
@Serializable
data class RemoteAiChatResponse(
    @SerialName("response") val response: String
)

// ==================== Tripadvisor DTOs ====================

@Serializable
data class NearbyTripadvisorReviewHighlightDto(
    @SerialName("category") val category: String,
    @SerialName("score") val score: Double? = null,
    @SerialName("summary") val summary: String? = null,
    @SerialName("quotes") val quotes: List<String> = emptyList()
)

@Serializable
data class NearbyTripadvisorReviewDto(
    @SerialName("title") val title: String? = null,
    @SerialName("snippet") val snippet: String? = null,
    @SerialName("rating") val rating: Int? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("author") val author: String? = null
)

@Serializable
data class NearbyTripadvisorNearbyItemDto(
    @SerialName("title") val title: String,
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviewsCount") val reviewsCount: Int? = null,
    @SerialName("distance") val distance: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null
)
