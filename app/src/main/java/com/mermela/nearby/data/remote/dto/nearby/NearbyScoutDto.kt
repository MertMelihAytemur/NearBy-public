package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ==================== Scout (AI-powered Search) DTOs ====================

/**
 * Scout search request — natural language place discovery.
 */
@Serializable
data class RemoteScoutSearchRequest(
    @SerialName("query") val query: String,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("conversationToken") val conversationToken: String? = null
)

/**
 * Scout search response — places + AI summary + conversation token.
 */
@Serializable
data class RemoteScoutSearchResponse(
    @SerialName("places") val places: List<RemoteScoutPlace>,
    @SerialName("aiSummary") val aiSummary: String,
    @SerialName("aiDetails") val aiDetails: List<RemoteScoutPlaceDetail> = emptyList(),
    @SerialName("conversationToken") val conversationToken: String? = null,
    @SerialName("relatedQuestions") val relatedQuestions: List<String> = emptyList()
)

/**
 * A place discovered by Scout — enriched with AI reasoning.
 */
@Serializable
data class RemoteScoutPlace(
    @SerialName("placeId") val placeId: String,
    @SerialName("dataCid") val dataCid: String? = null,
    @SerialName("name") val name: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("address") val address: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("userRatingsTotal") val userRatingsTotal: Int? = null,
    @SerialName("isOpenNow") val isOpenNow: Boolean? = null,
    @SerialName("photoUrls") val photoUrls: List<String> = emptyList(),
    @SerialName("phone") val phone: String? = null,
    @SerialName("website") val website: String? = null,
    @SerialName("types") val types: List<String> = emptyList(),
    @SerialName("priceLevel") val priceLevel: String? = null,
    @SerialName("aiReason") val aiReason: String? = null,
    
    // Tripadvisor enrichment - Full data
    @SerialName("tripadvisorRating") val tripadvisorRating: Double? = null,
    @SerialName("tripadvisorReviewCount") val tripadvisorReviewCount: Int? = null,
    @SerialName("tripadvisorRanking") val tripadvisorRanking: String? = null,
    @SerialName("tripadvisorCuisines") val tripadvisorCuisines: List<String> = emptyList(),
    @SerialName("tripadvisorMealTypes") val tripadvisorMealTypes: List<String> = emptyList(),
    @SerialName("tripadvisorDiningOptions") val tripadvisorDiningOptions: List<String> = emptyList(),
    @SerialName("tripadvisorImages") val tripadvisorImages: List<String> = emptyList(),
    @SerialName("tripadvisorReviewHighlights") val tripadvisorReviewHighlights: List<RemoteTripadvisorReviewHighlight> = emptyList(),
    @SerialName("tripadvisorTopReviews") val tripadvisorTopReviews: List<RemoteTripadvisorReview> = emptyList(),
    @SerialName("tripadvisorNearbyRestaurants") val tripadvisorNearbyRestaurants: List<RemoteTripadvisorNearbyItem> = emptyList(),
    @SerialName("tripadvisorNearbyAttractions") val tripadvisorNearbyAttractions: List<RemoteTripadvisorNearbyItem> = emptyList()
)

/**
 * AI reasoning for a specific place.
 */
@Serializable
data class RemoteScoutPlaceDetail(
    @SerialName("placeIndex") val placeIndex: Int,
    @SerialName("title") val title: String,
    @SerialName("snippet") val snippet: String
)

@Serializable
data class RemoteScoutChatRequest(
    @SerialName("conversationId") val conversationId: String? = null,
    @SerialName("messages") val messages: List<RemoteScoutChatMessageRequest>,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("country") val country: String? = null,
    @SerialName("currency") val currency: String? = null
)

@Serializable
data class RemoteCreateScoutChatBoxRequest(
    @SerialName("title") val title: String? = null
)

@Serializable
data class RemoteUpdateScoutChatBoxRequest(
    @SerialName("title") val title: String
)

@Serializable
data class RemoteScoutChatBox(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("lastMessagePreview") val lastMessagePreview: String? = null,
    @SerialName("lastMessageAt") val lastMessageAt: String? = null,
    @SerialName("createdAt") val createdAt: String,
    @SerialName("updatedAt") val updatedAt: String
)

@Serializable
data class RemoteScoutChatBoxListResponse(
    @SerialName("items") val items: List<RemoteScoutChatBox>
)

@Serializable
data class RemoteScoutChatHistoryResponse(
    @SerialName("chatBox") val chatBox: RemoteScoutChatBox,
    @SerialName("messages") val messages: List<RemoteScoutChatMessage>
)

@Serializable
data class RemoteDeleteScoutChatBoxResponse(
    @SerialName("deleted") val deleted: Boolean
)

@Serializable
data class RemoteScoutChatMessageRequest(
    @SerialName("role") val role: String,
    @SerialName("content") val content: String
)

@Serializable
data class RemoteScoutChatResponse(
    @SerialName("conversationId") val conversationId: String,
    @SerialName("chatBox") val chatBox: RemoteScoutChatBox,
    @SerialName("message") val message: RemoteScoutChatMessage,
    @SerialName("relatedQuestions") val relatedQuestions: List<String> = emptyList()
)

@Serializable
data class RemoteScoutChatMessage(
    @SerialName("id") val id: String? = null,
    @SerialName("role") val role: String,
    @SerialName("text") val text: String = "",
    @SerialName("blocks") val blocks: List<RemoteScoutChatBlock>,
    @SerialName("createdAt") val createdAt: String? = null
)

@Serializable
data class RemoteScoutChatReference(
    @SerialName("title") val title: String,
    @SerialName("url") val url: String,
    @SerialName("source") val source: String? = null
)

@Serializable
data class RemoteScoutChatActivityStep(
    @SerialName("id") val id: String,
    @SerialName("kind") val kind: String,
    @SerialName("status") val status: String = "completed"
)

@Serializable
data class RemoteScoutChatFlight(
    @SerialName("id") val id: String,
    @SerialName("airline") val airline: String,
    @SerialName("airlineLogo") val airlineLogo: String? = null,
    @SerialName("flightNumber") val flightNumber: String,
    @SerialName("departureAirport") val departureAirport: String = "",
    @SerialName("arrivalAirport") val arrivalAirport: String = "",
    @SerialName("departureTime") val departureTime: String,
    @SerialName("arrivalTime") val arrivalTime: String,
    @SerialName("durationMinutes") val durationMinutes: Int,
    @SerialName("stops") val stops: Int = 0,
    @SerialName("priceFormatted") val priceFormatted: String,
    @SerialName("bookingUrl") val bookingUrl: String? = null,
    @SerialName("extensions") val extensions: List<String> = emptyList()
)

@Serializable
data class RemoteScoutChatHotel(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviewsCount") val reviewsCount: Int = 0,
    @SerialName("pricePerNightFormatted") val pricePerNightFormatted: String,
    @SerialName("totalPriceFormatted") val totalPriceFormatted: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("bookingUrl") val bookingUrl: String? = null,
    @SerialName("amenities") val amenities: List<String> = emptyList()
)

@Serializable
data class RemoteScoutChatBlock(
    @SerialName("type") val type: String,
    @SerialName("text") val text: String? = null,
    @SerialName("places") val places: List<RemoteScoutPlace> = emptyList(),
    @SerialName("items") val items: List<String> = emptyList(),
    @SerialName("references") val references: List<RemoteScoutChatReference> = emptyList(),
    @SerialName("flights") val flights: List<RemoteScoutChatFlight> = emptyList(),
    @SerialName("hotels") val hotels: List<RemoteScoutChatHotel> = emptyList(),
    @SerialName("activities") val activities: List<RemoteScoutChatActivityStep> = emptyList(),
    @SerialName("recommendation") val recommendation: RemoteScoutChatRecommendation? = null
)

@Serializable
data class RemoteScoutChatRecommendation(
    @SerialName("kind") val kind: String,
    @SerialName("whyChosen") val whyChosen: String,
    @SerialName("place") val place: RemoteScoutPlace? = null,
    @SerialName("flight") val flight: RemoteScoutChatFlight? = null,
    @SerialName("hotel") val hotel: RemoteScoutChatHotel? = null
)

// ==================== Tripadvisor DTOs ====================

@Serializable
data class RemoteTripadvisorReviewHighlight(
    @SerialName("category") val category: String,
    @SerialName("score") val score: Double? = null,
    @SerialName("summary") val summary: String? = null,
    @SerialName("quotes") val quotes: List<String> = emptyList()
)

@Serializable
data class RemoteTripadvisorReview(
    @SerialName("title") val title: String? = null,
    @SerialName("snippet") val snippet: String? = null,
    @SerialName("rating") val rating: Int? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("author") val author: String? = null
)

@Serializable
data class RemoteTripadvisorNearbyItem(
    @SerialName("title") val title: String,
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviewsCount") val reviewsCount: Int? = null,
    @SerialName("distance") val distance: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null
)
