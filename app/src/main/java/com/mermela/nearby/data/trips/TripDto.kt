package com.mermela.nearby.data.trips

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire shapes for the v2 assistant trips endpoints. One-to-one mirror of the
 * server's `com.nearby.assistant.trips` — field names must stay identical.
 */

@Serializable
data class TripStopNoteDto(
    @SerialName("type") val type: String,           // tip | caveat | highlight | context | timing
    @SerialName("text") val text: String,
    @SerialName("source") val source: String,       // reviews | wikipedia | web | hours
    @SerialName("sourceUrl") val sourceUrl: String? = null,
)

@Serializable
data class TripStopDto(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("timeHint") val timeHint: String? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("photoUrl") val photoUrl: String? = null,
    @SerialName("slot") val slot: String? = null,
    @SerialName("rationale") val rationale: String? = null,
    @SerialName("caveat") val caveat: String? = null,
    @SerialName("isHero") val isHero: Boolean = false,
    @SerialName("nextLegMinutes") val nextLegMinutes: Int? = null,
    @SerialName("legMode") val legMode: String? = null,
    @SerialName("notes") val notes: List<TripStopNoteDto> = emptyList(),
    @SerialName("matchedInterests") val matchedInterests: List<String> = emptyList(),
    @SerialName("visited") val visited: Boolean = false,
)

@Serializable
data class TripDayDto(
    @SerialName("dayLabel") val dayLabel: String,
    @SerialName("stops") val stops: List<TripStopDto> = emptyList(),
    @SerialName("walkingMeters") val walkingMeters: Int? = null,
    @SerialName("maxIntraMeters") val maxIntraMeters: Int? = null,
    @SerialName("theme") val theme: String? = null,
    @SerialName("geoCluster") val geoCluster: String? = null,
    @SerialName("routeSummary") val routeSummary: String? = null,
    @SerialName("driveTime") val driveTime: String? = null,
)

@Serializable
data class AssistantTripDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("destination") val destination: String,
    @SerialName("totalDays") val totalDays: Int,
    @SerialName("days") val days: List<TripDayDto> = emptyList(),
    @SerialName("coverPhotoUrl") val coverPhotoUrl: String? = null,
    @SerialName("status") val status: String = "planned",
    @SerialName("startDate") val startDate: String? = null,
    @SerialName("partySize") val partySize: Int? = null,
    @SerialName("bookings") val bookings: List<TripBookingDto> = emptyList(),
    @SerialName("createdAt") val createdAt: String? = null,
    @SerialName("updatedAt") val updatedAt: String? = null,
) {
    val spotCount: Int get() = days.sumOf { it.stops.size }
    val visitedCount: Int get() = days.sumOf { d -> d.stops.count { it.visited } }
}

@Serializable
data class TripListItemDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("destination") val destination: String,
    @SerialName("totalDays") val totalDays: Int,
    @SerialName("spotCount") val spotCount: Int,
    @SerialName("visitedCount") val visitedCount: Int = 0,
    @SerialName("coverPhotoUrl") val coverPhotoUrl: String? = null,
    @SerialName("photoUrls") val photoUrls: List<String> = emptyList(),
    @SerialName("status") val status: String = "planned",
    @SerialName("startDate") val startDate: String? = null,
    @SerialName("partySize") val partySize: Int? = null,
    @SerialName("previewCoords") val previewCoords: List<String> = emptyList(),
    @SerialName("currentDay") val currentDay: Int = 1,
    @SerialName("updatedAt") val updatedAt: String? = null,
)

@Serializable
data class TripListResponseDto(
    @SerialName("trips") val trips: List<TripListItemDto> = emptyList(),
)

@Serializable
data class TripCurationQuestionDto(
    @SerialName("kind") val kind: String,
    @SerialName("placeIds") val placeIds: List<String> = emptyList(),
    @SerialName("placeNames") val placeNames: List<String> = emptyList(),
    @SerialName("minutes") val minutes: Int? = null,
    @SerialName("count") val count: Int? = null,
)

@Serializable
data class TripPreviewResponseDto(
    @SerialName("days") val days: List<TripDayDto> = emptyList(),
    @SerialName("curation") val curation: List<TripCurationQuestionDto> = emptyList(),
)

@Serializable
data class TripCreateV2ResponseDto(
    @SerialName("trip") val trip: AssistantTripDto,
    @SerialName("curation") val curation: List<TripCurationQuestionDto> = emptyList(),
)

@Serializable
data class TripBookingDto(
    @SerialName("id") val id: String,
    @SerialName("tripId") val tripId: String,
    @SerialName("type") val type: String,
    @SerialName("title") val title: String,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("priceText") val priceText: String? = null,
    @SerialName("bookingUrl") val bookingUrl: String? = null,
    @SerialName("startDate") val startDate: String? = null,
    @SerialName("endDate") val endDate: String? = null,
    @SerialName("payloadJson") val payloadJson: String? = null,
    @SerialName("status") val status: String = "selected",
    @SerialName("createdAt") val createdAt: String? = null,
)

@Serializable
data class AddBookingRequestDto(
    @SerialName("type") val type: String,
    @SerialName("title") val title: String,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("priceText") val priceText: String? = null,
    @SerialName("bookingUrl") val bookingUrl: String? = null,
    @SerialName("startDate") val startDate: String? = null,
    @SerialName("endDate") val endDate: String? = null,
    @SerialName("payloadJson") val payloadJson: String? = null,
)

@Serializable
data class TripPatchRequestDto(
    @SerialName("status") val status: String? = null,
    @SerialName("startDate") val startDate: String? = null,
    @SerialName("partySize") val partySize: Int? = null,
)

@Serializable
data class TripStartRequestDto(
    @SerialName("startDate") val startDate: String,
)

@Serializable
data class StopVisitedRequestDto(
    @SerialName("dayIndex") val dayIndex: Int,
    @SerialName("stopIndex") val stopIndex: Int,
    @SerialName("visited") val visited: Boolean,
)
