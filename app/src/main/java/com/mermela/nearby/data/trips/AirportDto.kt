package com.mermela.nearby.data.trips

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AirportCountriesResponseDto(
    @SerialName("countries") val countries: List<String> = emptyList(),
)

@Serializable
data class AirportOptionDto(
    @SerialName("iata") val iata: String,
    @SerialName("name") val name: String,
    @SerialName("city") val city: String? = null,
)

@Serializable
data class CountryAirportsResponseDto(
    @SerialName("country") val country: String,
    @SerialName("airports") val airports: List<AirportOptionDto> = emptyList(),
)

@Serializable
data class FlightPrefillResponseDto(
    @SerialName("countries") val countries: List<String> = emptyList(),
    @SerialName("originCountry") val originCountry: String? = null,
    @SerialName("originAirport") val originAirport: String? = null,
    @SerialName("originAirports") val originAirports: List<AirportOptionDto> = emptyList(),
    @SerialName("destCountry") val destCountry: String? = null,
    @SerialName("destAirport") val destAirport: String? = null,
    @SerialName("destAirports") val destAirports: List<AirportOptionDto> = emptyList(),
)
