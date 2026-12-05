package com.mermela.nearby.domain.model

data class TripPlanDraft(
    val destination: City,
    val daysCount: Int,
    val interests: List<String>,
    // val clusters: List<Cluster> = emptyList(), // Future optimization
    val recommendedPlaces: List<RecommendedPlace>,
    val itineraryDays: List<DayPlan>
)

data class RecommendedPlace(
    val id: String,
    val name: String,
    val location: Location, // LatLng wrapper or similar
    val category: String,
    val score: Double,
    val reason: String,
    val estimatedDurationMinutes: Int,
    val imageUrl: String? = null
)

data class DayPlan(
    val dayNumber: Int,
    val title: String, // e.g., "Day 1: Historic Center"
    val placeIds: List<String> // Ordered list of place IDs
)

data class Location(
    val latitude: Double,
    val longitude: Double
)
