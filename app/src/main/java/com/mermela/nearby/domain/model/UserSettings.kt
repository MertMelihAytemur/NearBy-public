package com.mermela.nearby.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.mermela.nearby.R

/**
 * User preferences/settings model.
 */
@Serializable
data class UserSettings(
    @SerialName("hasCompletedOnboarding") val hasCompletedOnboarding: Boolean = false,
    @SerialName("distanceUnit") val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    @SerialName("lastSearchQuery") val lastSearchQuery: String? = null,
    @SerialName("defaultSearchRadius") val defaultSearchRadius: Int = 5000, // in meters
    @SerialName("mapZoomLevel") val mapZoomLevel: Float = 14f,
    @SerialName("showOpenNowByDefault") val showOpenNowByDefault: Boolean = false,
    @SerialName("notificationsEnabled") val notificationsEnabled: Boolean = true,
    @SerialName("darkModeEnabled") val darkModeEnabled: Boolean = false,
    @SerialName("homeRadiusMeters") val homeRadiusMeters: Int = 5000
)

/**
 * Distance unit preference.
 */
@Serializable
@SerialName("com.mermela.nearby.domain.model.DistanceUnit")
enum class DistanceUnit(val nameRes: Int, val abbreviation: String) {
    @SerialName("KILOMETERS") KILOMETERS(R.string.distance_unit_kilometers, "km"),
    @SerialName("MILES") MILES(R.string.distance_unit_miles, "mi");
    
    val displayName: String get() = "" // Temporary
    
    fun convert(meters: Double): Double {
        return when (this) {
            KILOMETERS -> meters / 1000.0
            MILES -> meters / 1609.344
        }
    }
    
    fun format(meters: Double): String {
        val value = convert(meters)
        return if (value < 1) {
            when (this) {
                KILOMETERS -> "${(meters).toInt()} m"
                MILES -> "${(meters * 3.28084).toInt()} ft"
            }
        } else {
            String.format("%.1f %s", value, abbreviation)
        }
    }
}
