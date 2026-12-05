package com.mermela.nearby.domain.model

import androidx.annotation.Keep
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a country with its available cities for location selection.
 */
@Serializable
@Keep
data class Country(
    @SerialName("code") val code: String,
    @SerialName("name") val name: String,
    @SerialName("nameLocal") val nameLocal: String,
    @SerialName("cities") val cities: List<City>,
    @SerialName("flag") val flag: String? = null
)

/**
 * Represents a city with coordinates for location selection.
 */
@Serializable
@Keep
data class City(
    @SerialName("name") val name: String,
    @SerialName("nameLocal") val nameLocal: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("id") val id: String? = null,
    @SerialName("airportCode") val airportCode: String? = null
) {
    fun toLatLng(): LatLng = LatLng(latitude, longitude)
}

/**
 * Represents the currently selected location source.
 */
@Serializable
@Keep
sealed class SelectedLocation {
    /**
     * Using the device's current GPS location.
     */
    @Serializable
    @Keep
    data object CurrentLocation : SelectedLocation()
    
    /**
     * Using the default location (Istanbul) when no permission or location unavailable.
     */
    @Serializable
    @Keep
    data object DefaultLocation : SelectedLocation()
    
    /**
     * User manually selected a city from the picker.
     */
    @Serializable
    @Keep
    data class ManuallySelected(
        @SerialName("city") val city: City,
        @SerialName("country") val country: Country
    ) : SelectedLocation()

    /**
     * User picked a location on the map.
     */
    @Serializable
    @Keep
    data class MapPicked(
        @SerialName("latitude") val latitude: Double,
        @SerialName("longitude") val longitude: Double,
        @SerialName("locationName") val locationName: String
    ) : SelectedLocation()
}
