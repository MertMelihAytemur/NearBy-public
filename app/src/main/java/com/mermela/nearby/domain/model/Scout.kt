package com.mermela.nearby.domain.model

import androidx.annotation.Keep
import kotlinx.serialization.SerialName

/**
 * Domain-level response for Scout AI-powered search.
 */
@Keep
data class ScoutSearchResponse(
    val places: List<ScoutPlace>,
    val aiSummary: String,
    val aiDetails: List<ScoutPlaceDetail> = emptyList(),
    val conversationToken: String? = null,
    val relatedQuestions: List<String> = emptyList()
)

/**
 * Domain model for a place discovered by Scout.
 * Similar to regular Place but includes aiReason.
 */
@Keep
data class ScoutPlace(
    val placeId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val address: String? = null,
    val rating: Double? = null,
    val userRatingsTotal: Int? = null,
    val isOpenNow: Boolean? = null,
    val photoUrls: List<String> = emptyList(),
    val phone: String? = null,
    val website: String? = null,
    val types: List<String> = emptyList(),
    val priceLevel: String? = null,
    val aiReason: String? = null,
    val isSaved: Boolean = false, // Added locally for UI state
    
    // Tripadvisor enrichment - Full data
    @SerialName("tripadvisorRating") val tripadvisorRating: Double? = null,
    @SerialName("tripadvisorReviewCount") val tripadvisorReviewCount: Int? = null,
    @SerialName("tripadvisorRanking") val tripadvisorRanking: String? = null,
    @SerialName("tripadvisorCuisines") val tripadvisorCuisines: List<String> = emptyList(),
    @SerialName("tripadvisorMealTypes") val tripadvisorMealTypes: List<String> = emptyList(),
    @SerialName("tripadvisorDiningOptions") val tripadvisorDiningOptions: List<String> = emptyList(),
    @SerialName("tripadvisorImages") val tripadvisorImages: List<String> = emptyList(),
    @SerialName("tripadvisorReviewHighlights") val tripadvisorReviewHighlights: List<TripadvisorReviewHighlight> = emptyList(),
    @SerialName("tripadvisorTopReviews") val tripadvisorTopReviews: List<TripadvisorReview> = emptyList(),
    @SerialName("tripadvisorNearbyRestaurants") val tripadvisorNearbyRestaurants: List<TripadvisorNearbyItem> = emptyList(),
    @SerialName("tripadvisorNearbyAttractions") val tripadvisorNearbyAttractions: List<TripadvisorNearbyItem> = emptyList()
) {
    val latLng: LatLng get() = LatLng(latitude, longitude)
    
    val formattedRating: String
        get() = rating?.let { String.format("%.1f", it) } ?: "N/A"
    
    val formattedTripadvisorRating: String
        get() = tripadvisorRating?.let { String.format("%.1f", it) } ?: "N/A"
    
    val hasTripadvisorData: Boolean
        get() = tripadvisorRating != null || tripadvisorRanking != null
    
    val firstPhotoUrl: String? get() = photoUrls.firstOrNull()
}

/**
 * AI detail/reasoning for a specific place.
 */
@Keep
data class ScoutPlaceDetail(
    val placeIndex: Int,
    val title: String,
    val snippet: String
)

@Keep
data class ScoutChatRequest(
    val conversationId: String? = null,
    val messages: List<ScoutChatMessageRequest>,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val language: String? = null,
    val country: String? = null,
    val currency: String? = null
)

@Keep
data class ScoutChatBox(
    val id: String,
    val title: String,
    val lastMessagePreview: String? = null,
    val lastMessageAt: String? = null,
    val createdAt: String,
    val updatedAt: String
)

@Keep
data class ScoutChatHistoryResponse(
    val chatBox: ScoutChatBox,
    val messages: List<ScoutChatMessage>
)

@Keep
data class ScoutChatMessageRequest(
    val role: String,
    val content: String
)

@Keep
data class ScoutChatResponse(
    val conversationId: String,
    val chatBox: ScoutChatBox,
    val message: ScoutChatMessage,
    val relatedQuestions: List<String> = emptyList()
)

/**
 * One event from the `/v1/scout/chat` SSE consumer. Emitted in this order in a
 * successful turn:
 *
 *   [Thinking] → 1..N [BlockReceived] → [Completed]
 *
 * [Failed] terminates the stream early; the caller must treat any partial
 * blocks already collected as discarded and surface the error.
 */
sealed interface ScoutChatStreamEvent {
    /** Server acknowledged the turn and is working. */
    data object Thinking : ScoutChatStreamEvent

    /** One structured block of the assistant's answer, ready to render. */
    @Keep
    data class BlockReceived(val block: ScoutChatBlock) : ScoutChatStreamEvent

    /** Final tail of a successful turn — chat-box metadata, correlation id, and the suggestion-chip set the server picked. */
    @Keep
    data class Completed(
        val conversationId: String,
        val chatBox: ScoutChatBox,
        val relatedQuestions: List<String> = emptyList(),
    ) : ScoutChatStreamEvent

    /** Server reported a failure. `code` is one of the ErrorCode names; `userMessage` is end-user safe. */
    @Keep
    data class Failed(val code: String, val userMessage: String) : ScoutChatStreamEvent
}

@Keep
data class ScoutChatMessage(
    val id: String? = null,
    val role: String,
    val text: String = "",
    val blocks: List<ScoutChatBlock>,
    val createdAt: String? = null
)

@Keep
data class ScoutChatReference(
    val title: String,
    val url: String,
    val source: String? = null
)

@Keep
data class ScoutChatActivityStep(
    val id: String,
    val kind: String,
    val status: String = "completed"
)

@Keep
data class ScoutChatFlight(
    val id: String,
    val airline: String,
    val airlineLogo: String? = null,
    val flightNumber: String,
    val departureAirport: String = "",
    val arrivalAirport: String = "",
    val departureTime: String,
    val arrivalTime: String,
    val durationMinutes: Int,
    val stops: Int = 0,
    val priceFormatted: String,
    val bookingUrl: String? = null,
    val extensions: List<String> = emptyList()
)

@Keep
data class ScoutChatHotel(
    val id: String,
    val name: String,
    val placeId: String? = null,
    val imageUrl: String? = null,
    val rating: Double? = null,
    val reviewsCount: Int = 0,
    val pricePerNightFormatted: String,
    val totalPriceFormatted: String? = null,
    val latitude: Double,
    val longitude: Double,
    val bookingUrl: String? = null,
    val amenities: List<String> = emptyList()
)

@Keep
data class ScoutChatBlock(
    val type: String,
    val text: String? = null,
    val places: List<ScoutPlace> = emptyList(),
    val items: List<String> = emptyList(),
    val references: List<ScoutChatReference> = emptyList(),
    val flights: List<ScoutChatFlight> = emptyList(),
    val hotels: List<ScoutChatHotel> = emptyList(),
    val activities: List<ScoutChatActivityStep> = emptyList(),
    val recommendation: ScoutChatRecommendation? = null
)

/**
 * Server's "I'd pick this one" decision for a chat turn.
 *
 * Travels inside a [ScoutChatBlock] with `type == "recommendation"`. Render as a
 * pinned card above the prose so the user can decide in one glance rather than
 * scanning every candidate. `kind` discriminates which nested field is populated
 * (exactly one of place / flight / hotel). `whyChosen` is the AI-authored 3-line
 * rationale grounded in the candidate's actual attributes.
 */
@Keep
data class ScoutChatRecommendation(
    val kind: String,  // "place" | "flight" | "hotel"
    val whyChosen: String,
    val place: ScoutPlace? = null,
    val flight: ScoutChatFlight? = null,
    val hotel: ScoutChatHotel? = null
)
