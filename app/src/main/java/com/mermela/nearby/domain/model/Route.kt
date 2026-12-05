package com.mermela.nearby.domain.model
import com.mermela.nearby.R

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Route tags for categorization.
 */
@Serializable
@SerialName("com.mermela.nearby.domain.model.RouteTag")
enum class RouteTag(val nameRes: Int, val icon: String) {
    @SerialName("FOOD") FOOD(R.string.tag_food, "🍽️"),
    @SerialName("WALKING") WALKING(R.string.tag_walking, "🚶"),
    @SerialName("NATURE") NATURE(R.string.tag_nature, "🌲"),
    @SerialName("SHOPPING") SHOPPING(R.string.tag_shopping, "🛍️"),
    @SerialName("BUSINESS") BUSINESS(R.string.tag_business, "💼"),
    @SerialName("NIGHTLIFE") NIGHTLIFE(R.string.tag_nightlife, "🌙"),
    @SerialName("CULTURE") CULTURE(R.string.tag_culture, "🏛️"),
    @SerialName("SPORTS") SPORTS(R.string.tag_sports, "⚽");

    val displayName: String get() = "" // Temporary
}

/**
 * Route optimization preferences.
 */
@Serializable
@SerialName("com.mermela.nearby.domain.model.OptimizationPreference")
enum class OptimizationPreference(val nameRes: Int, val icon: String) {
    @SerialName("FASTEST") FASTEST(R.string.optimization_fastest, "⚡"),
    @SerialName("OPEN_NOW_PRIORITY") OPEN_NOW_PRIORITY(R.string.optimization_open_now, "🕐"),
    @SerialName("SHORTEST_DISTANCE") SHORTEST_DISTANCE(R.string.optimization_shortest, "📍");

    val displayName: String get() = "" // Temporary
}

/**
 * Travel mode between stops.
 */
@Serializable
@SerialName("com.mermela.nearby.domain.model.TravelMode")
enum class TravelMode(val nameRes: Int, val icon: String) {
    @SerialName("WALKING") WALKING(R.string.travel_mode_walking, "🚶"),
    @SerialName("DRIVING") DRIVING(R.string.travel_mode_driving, "🚗"),
    @SerialName("TRANSIT") TRANSIT(R.string.travel_mode_transit, "🚌");

    val displayName: String get() = "" // Temporary
}

/**
 * Common amenities for places like camping sites, parks, etc.
 */
@Serializable
@SerialName("com.mermela.nearby.domain.model.Amenity")
enum class Amenity(val nameRes: Int, val icon: String) {
    @SerialName("ELECTRICITY") ELECTRICITY(R.string.amenity_electricity, "⚡"),
    @SerialName("WATER") WATER(R.string.amenity_water, "🚰"),
    @SerialName("WIFI") WIFI(R.string.amenity_wifi, "📶"),
    @SerialName("TOILET") TOILET(R.string.amenity_toilet, "🚻"),
    @SerialName("SHOWER") SHOWER(R.string.amenity_shower, "🚿"),
    @SerialName("FIRE") FIRE(R.string.amenity_fire, "🔥"),
    @SerialName("PARKING") PARKING(R.string.amenity_parking, "🅿️"),
    @SerialName("MARKET") MARKET(R.string.amenity_market, "🛒"),
    @SerialName("DOGS_ALLOWED") DOGS_ALLOWED(R.string.amenity_dogs_allowed, "🦮"),
    @SerialName("WHEELCHAIR") WHEELCHAIR(R.string.amenity_wheelchair, "♿"),
    @SerialName("VEGETARIAN") VEGETARIAN(R.string.amenity_vegetarian, "🥗"),
    @SerialName("OUTDOOR_SEATING") OUTDOOR_SEATING(R.string.amenity_outdoor_seating, "☀️"),
    @SerialName("KIDS_FRIENDLY") KIDS_FRIENDLY(R.string.amenity_kids_friendly, "👶");

    val displayName: String get() = "" // Temporary
}

/**
 * Domain model representing a user-created route.
 */
@Serializable
data class Route(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("stops") val stops: List<RouteStop>,
    @SerialName("totalDistanceMeters") val totalDistanceMeters: Double = 0.0,
    @SerialName("totalDurationMinutes") val totalDurationMinutes: Int = 0,
    @SerialName("notes") val notes: String? = null,
    @SerialName("tags") val tags: List<RouteTag> = emptyList(),
    @SerialName("isPublic") val isPublic: Boolean = false,
    @SerialName("optimizationPreference") val optimizationPreference: OptimizationPreference = OptimizationPreference.FASTEST,
    @SerialName("travelMode") val travelMode: TravelMode = TravelMode.DRIVING,
    @SerialName("planDate") val planDate: Long? = null,
    @SerialName("createdAt") val createdAt: Long = System.currentTimeMillis(),
    @SerialName("updatedAt") val updatedAt: Long = System.currentTimeMillis()
) {
    val stopCount: Int get() = stops.size
    
    val formattedDistance: String
        get() = when {
            totalDistanceMeters >= 1000 -> String.format("%.1f km", totalDistanceMeters / 1000)
            else -> String.format("%.0f m", totalDistanceMeters)
        }
    
    val formattedDuration: String
        get() = when {
            totalDurationMinutes >= 60 -> {
                val hours = totalDurationMinutes / 60
                val mins = totalDurationMinutes % 60
                if (mins > 0) "${hours}s ${mins}dk" else "${hours}s"
            }
            else -> "${totalDurationMinutes}dk"
        }
    
    val startLocation: RouteStop? get() = stops.firstOrNull()
    val endLocation: RouteStop? get() = stops.lastOrNull()
}

/**
 * A stop/point in a route.
 * Can be either a Place (from Google Places) or just a location (from autocomplete).
 */
@Serializable
data class RouteStop(
    @SerialName("id") val id: String,
    @SerialName("order") val order: Int,
    @SerialName("name") val name: String,
    @SerialName("address") val address: String?,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("photoReference") val photoReference: String? = null,
    @SerialName("isPlace") val isPlace: Boolean = placeId != null,
    @SerialName("distanceFromPrevious") val distanceFromPrevious: Double? = null,
    // New fields for enhanced route planning
    @SerialName("dwellTimeMinutes") val dwellTimeMinutes: Int = 30,
    @SerialName("arrivalTime") val arrivalTime: String? = null,
    @SerialName("travelTimeFromPrevious") val travelTimeFromPrevious: Int? = null,
    @SerialName("travelModeFromPrevious") val travelModeFromPrevious: TravelMode = TravelMode.DRIVING,
    @SerialName("openingWarning") val openingWarning: String? = null,
    @SerialName("isOpenNow") val isOpenNow: Boolean? = null,
    @SerialName("amenities") val amenities: List<Amenity> = emptyList(),
    @SerialName("costEstimate") val costEstimate: Double? = null,
    @SerialName("stopNotes") val stopNotes: String? = null,
    // Real amenities from Google
    @SerialName("hasRestroom") val hasRestroom: Boolean? = null,
    @SerialName("wheelchairAccessible") val wheelchairAccessible: Boolean? = null,
    @SerialName("allowsDogs") val allowsDogs: Boolean? = null,
    @SerialName("servesVegetarianFood") val servesVegetarianFood: Boolean? = null,
    @SerialName("outdoorSeating") val outdoorSeating: Boolean? = null,
    @SerialName("goodForChildren") val goodForChildren: Boolean? = null
) {
    val latLng: LatLng get() = LatLng(latitude, longitude)
    
    val formattedDistanceFromPrevious: String?
        get() = distanceFromPrevious?.let { dist ->
            when {
                dist >= 1000 -> String.format("%.1f km", dist / 1000)
                else -> String.format("%.0f m", dist)
            }
        }
    
    val formattedTravelTime: String?
        get() = travelTimeFromPrevious?.let { time ->
            when {
                time >= 60 -> "${time / 60}s ${time % 60}dk"
                else -> "${time}dk"
            }
        }
    
    val formattedDwellTime: String
        get() = when {
            dwellTimeMinutes >= 60 -> {
                val hours = dwellTimeMinutes / 60
                val mins = dwellTimeMinutes % 60
                if (mins > 0) "${hours}s ${mins}dk" else "${hours}s"
            }
            else -> "${dwellTimeMinutes}dk"
        }
}

/**
 * Travel information between two stops.
 */
@Serializable
data class TravelInfo(
    @SerialName("durationMinutes") val durationMinutes: Int,
    @SerialName("distanceMeters") val distanceMeters: Double,
    @SerialName("travelMode") val travelMode: TravelMode
) {
    val formattedDuration: String
        get() = when {
            durationMinutes >= 60 -> "${durationMinutes / 60}s ${durationMinutes % 60}dk"
            else -> "${durationMinutes}dk"
        }
    
    val formattedDistance: String
        get() = when {
            distanceMeters >= 1000 -> String.format("%.1f km", distanceMeters / 1000)
            else -> String.format("%.0f m", distanceMeters)
        }
}

/**
 * Helper to convert Place to RouteStop
 */
fun Place.toRouteStop(order: Int): RouteStop {
    return RouteStop(
        id = java.util.UUID.randomUUID().toString(),
        order = order,
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
        placeId = placeId,
        rating = rating,
        photoReference = photoReferences.firstOrNull(),
        isOpenNow = isOpenNow
    )
}
