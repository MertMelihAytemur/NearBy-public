package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Travel Mode Backend DTOs
 */

@Serializable
data class TripDraftDto(
    @SerialName("id") val id: String,
    @SerialName("userId") val userId: String,
    @SerialName("destination") val destination: TripDestinationDto,
    @SerialName("durationDays") val durationDays: Int,
    @SerialName("interests") val interests: List<String>,
    @SerialName("status") val status: String,
    @SerialName("generationProgress") val generationProgress: Float = 0f,
    @SerialName("generationStep") val generationStep: String? = null,
    @SerialName("eventType") val eventType: String? = null, // "progress", "day_completed", "completed", "error"
    @SerialName("completedDay") val completedDay: TripDayDto? = null, // Day data when eventType is "day_completed"
    @SerialName("days") val days: List<TripDayDto> = emptyList(),
    @SerialName("createdAt") val createdAt: String,
    @SerialName("expiresAt") val expiresAt: String
)

@Serializable
data class TripDto(
    @SerialName("id") val id: String,
    @SerialName("userId") val userId: String,
    @SerialName("draftId") val draftId: String? = null,
    @SerialName("destination") val destination: TripDestinationDto,
    @SerialName("durationDays") val durationDays: Int,
    @SerialName("interests") val interests: List<String>,
    @SerialName("status") val status: String,
    @SerialName("version") val version: Int = 1,
    @SerialName("source") val source: String = "ai",
    @SerialName("tripName") val tripName: String? = null,
    @SerialName("days") val days: List<TripDayDto>,
    @SerialName("startedAt") val startedAt: String,
    @SerialName("completedAt") val completedAt: String? = null,
    @SerialName("createdAt") val createdAt: String,
    @SerialName("updatedAt") val updatedAt: String
)

@Serializable
data class TripDayDto(
    @SerialName("id") val id: String,
    @SerialName("dayNumber") val dayNumber: Int,
    @SerialName("title") val title: String,
    @SerialName("places") val places: List<TripPlaceDto>,
    @SerialName("polylineEncoded") val polylineEncoded: String? = null
)

@Serializable
data class TripPlaceDto(
    @SerialName("id") val id: String,
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("nameLocal") val nameLocal: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("category") val category: String,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("estimatedMinutes") val estimatedMinutes: Int,
    @SerialName("reason") val reason: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("orderIndex") val orderIndex: Int,
    @SerialName("visited") val visited: Boolean = false
)

@Serializable
data class TripDestinationDto(
    @SerialName("cityId") val cityId: String,
    @SerialName("cityName") val cityName: String,
    @SerialName("cityLocalName") val cityLocalName: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("airportCode") val airportCode: String? = null
)

@Serializable
data class TripsHistoryResponseDto(
    @SerialName("trips") val trips: List<TripSummaryDto>,
    @SerialName("totalCount") val totalCount: Int,
    @SerialName("hasMore") val hasMore: Boolean
)

@Serializable
data class TripSummaryDto(
    @SerialName("id") val id: String,
    @SerialName("destination") val destination: TripDestinationDto,
    @SerialName("durationDays") val durationDays: Int,
    @SerialName("status") val status: String,
    @SerialName("placesCount") val placesCount: Int,
    @SerialName("startedAt") val startedAt: String,
    @SerialName("previewImages") val previewImages: List<String> = emptyList()
)

// Request bodies

@Serializable
data class CreateManualTripRequestDto(
    @SerialName("cityId") val cityId: String,
    @SerialName("cityName") val cityName: String,
    @SerialName("cityLocalName") val cityLocalName: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("durationDays") val durationDays: Int,
    @SerialName("tripName") val tripName: String? = null,
    @SerialName("airportCode") val airportCode: String? = null,
    @SerialName("days") val days: List<ManualTripDayRequestDto>? = null
)

@Serializable
data class ManualTripDayRequestDto(
    @SerialName("dayNumber") val dayNumber: Int,
    @SerialName("title") val title: String,
    @SerialName("places") val places: List<ManualTripPlaceRequestDto> = emptyList()
)

@Serializable
data class ManualTripPlaceRequestDto(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("category") val category: String,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("estimatedMinutes") val estimatedMinutes: Int = 60
)

@Serializable
data class CreateDraftRequestDto(
    @SerialName("cityId") val cityId: String,
    @SerialName("cityName") val cityName: String,
    @SerialName("cityLocalName") val cityLocalName: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("durationDays") val durationDays: Int,
    @SerialName("interests") val interests: List<String>,
    @SerialName("language") val language: String? = null,
    @SerialName("airportCode") val airportCode: String? = null,
    // Travel profile fields (Phase 1)
    @SerialName("travelType") val travelType: String? = null,
    @SerialName("hasChildren") val hasChildren: Boolean = false,
    @SerialName("childAges") val childAges: List<Int> = emptyList(),
    @SerialName("budgetLevel") val budgetLevel: String? = null,
    @SerialName("transportPreference") val transportPreference: String? = null,
    @SerialName("dailyPace") val dailyPace: String? = null,
    @SerialName("dietaryRestrictions") val dietaryRestrictions: List<String> = emptyList(),
    @SerialName("accessibilityNeeds") val accessibilityNeeds: Boolean = false
)

// ==================== REVISION DTOs (Phase 2) ====================

@Serializable
data class RevisionRequestDto(
    @SerialName("type") val type: String,          // replace_place, lighten_day, intensify_day, change_theme, freeform
    @SerialName("dayNumber") val dayNumber: Int? = null,
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("language") val language: String? = null
)

@Serializable
data class RevisionResponseDto(
    @SerialName("success") val success: Boolean,
    @SerialName("revisedDay") val revisedDay: TripDayDto? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("version") val version: Int? = null
)

// ==================== LIVE ASSISTANT DTOs (Phase 3) ====================

@Serializable
data class AssistantRequestDto(
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("tripId") val tripId: String,
    @SerialName("dayNumber") val dayNumber: Int? = null,
    @SerialName("query") val query: String? = null,
    @SerialName("language") val language: String? = null
)

@Serializable
data class AssistantSuggestionDto(
    @SerialName("type") val type: String,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String,
    @SerialName("searchQuery") val searchQuery: String? = null
)

@Serializable
data class AssistantResponseDto(
    @SerialName("greeting") val greeting: String,
    @SerialName("currentContext") val currentContext: String,
    @SerialName("suggestions") val suggestions: List<AssistantSuggestionDto> = emptyList(),
    @SerialName("answer") val answer: String? = null
)

// ==================== TRAVEL PROFILE + BUDGET DTOs (Phase 4) ====================

@Serializable
data class TravelProfileDto(
    @SerialName("totalTrips") val totalTrips: Int = 0,
    @SerialName("visitedCities") val visitedCities: List<String> = emptyList(),
    @SerialName("favoriteCategories") val favoriteCategories: List<String> = emptyList(),
    @SerialName("avgDailyPlaces") val avgDailyPlaces: Double? = null,
    @SerialName("preferredPace") val preferredPace: String? = null,
    @SerialName("preferredBudget") val preferredBudget: String? = null,
    @SerialName("preferredTravelType") val preferredTravelType: String? = null,
    @SerialName("topInterests") val topInterests: List<String> = emptyList(),
    @SerialName("totalEstimatedSpend") val totalEstimatedSpend: Double = 0.0,
    @SerialName("currency") val currency: String = "USD"
)

@Serializable
data class BudgetRequestDto(
    @SerialName("tripId") val tripId: String,
    @SerialName("currency") val currency: String = "USD",
    @SerialName("language") val language: String? = null
)

@Serializable
data class BudgetCategoryBreakdownDto(
    @SerialName("category") val category: String,
    @SerialName("estimatedCost") val estimatedCost: Double,
    @SerialName("description") val description: String
)

@Serializable
data class BudgetDayEstimateDto(
    @SerialName("dayNumber") val dayNumber: Int,
    @SerialName("title") val title: String,
    @SerialName("totalCost") val totalCost: Double,
    @SerialName("breakdown") val breakdown: List<BudgetCategoryBreakdownDto> = emptyList()
)

@Serializable
data class BudgetEstimateResponseDto(
    @SerialName("tripId") val tripId: String,
    @SerialName("currency") val currency: String,
    @SerialName("totalEstimate") val totalEstimate: Double,
    @SerialName("dailyAverage") val dailyAverage: Double,
    @SerialName("days") val days: List<BudgetDayEstimateDto> = emptyList(),
    @SerialName("tips") val tips: List<String> = emptyList()
)

@Serializable
data class EditPlacesRequestDto(
    @SerialName("operation") val operation: String,
    @SerialName("dayNumber") val dayNumber: Int,
    @SerialName("payload") val payload: EditPayloadDto,
    @SerialName("localVersion") val localVersion: Int? = null
)

@Serializable
data class EditPayloadDto(
    @SerialName("placeIds") val placeIds: List<String>? = null,
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("afterPlaceId") val afterPlaceId: String? = null,
    @SerialName("newPlace") val newPlace: NewPlacePayloadDto? = null,
    @SerialName("oldPlaceId") val oldPlaceId: String? = null
)

@Serializable
data class NewPlacePayloadDto(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("nameLocal") val nameLocal: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("category") val category: String,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("estimatedMinutes") val estimatedMinutes: Int = 60,
    @SerialName("reason") val reason: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null
)

@Serializable
data class ToggleVisitedRequestDto(
    @SerialName("visited") val visited: Boolean
)

// Response bodies

@Serializable
data class DraftCreatedResponseDto(
    @SerialName("draftId") val draftId: String,
    @SerialName("status") val status: String,
    @SerialName("estimatedSeconds") val estimatedSeconds: Int = 15
)

@Serializable
data class TripApprovedResponseDto(
    @SerialName("tripId") val tripId: String,
    @SerialName("trip") val trip: TripDto
)

@Serializable
data class NearestAirportDto(
    @SerialName("airportCode") val airportCode: String?,
    @SerialName("airportName") val airportName: String?,
    @SerialName("distanceKm") val distanceKm: Double?
)

// ==================== TRIP CHAT DTOs (Phase 5) ====================

@Serializable
data class TripChatMessageDto(
    @SerialName("role") val role: String,
    @SerialName("content") val content: String
)

@Serializable
data class TripChatRequestDto(
    @SerialName("messages") val messages: List<TripChatMessageDto>,
    @SerialName("dayNumber") val dayNumber: Int? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("country") val country: String? = null,
    @SerialName("currency") val currency: String? = null
)

@Serializable
data class TripChatResponseDto(
    @SerialName("text") val text: String,
    @SerialName("places") val places: List<TripChatPlaceDto> = emptyList(),
    @SerialName("flights") val flights: List<TravelFlightOptionDto> = emptyList(),
    @SerialName("hotels") val hotels: List<TravelHotelOptionDto> = emptyList(),
    @SerialName("isRevision") val isRevision: Boolean = false,
    @SerialName("revisedDay") val revisedDay: TripDayDto? = null
)

@Serializable
data class TripChatPlaceDto(
    @SerialName("placeId") val placeId: String,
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
    @SerialName("aiReason") val aiReason: String? = null
)
