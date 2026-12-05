package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response wrapper for countries list from backend.
 */
@Serializable
data class CountriesResponseDto(
    @SerialName("countries") val countries: List<CountryDto>,
    @SerialName("continents") val continents: List<ContinentInfoDto>
)

/**
 * Country DTO from backend.
 */
@Serializable
data class CountryDto(
    @SerialName("code") val code: String,
    @SerialName("name") val name: String,
    @SerialName("localName") val localName: String? = null,
    @SerialName("continent") val continent: String,
    @SerialName("flag") val flag: String? = null
)

/**
 * Continent info DTO.
 */
@Serializable
data class ContinentInfoDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("countryCount") val countryCount: Int
)

/**
 * Response wrapper for cities list from backend.
 */
@Serializable
data class CitiesResponseDto(
    @SerialName("countryCode") val countryCode: String,
    @SerialName("countryName") val countryName: String,
    @SerialName("cities") val cities: List<CityDto>
)

/**
 * City DTO from backend.
 */
@Serializable
data class CityDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("localName") val localName: String? = null,
    @SerialName("countryCode") val countryCode: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("population") val population: Long? = null,
    @SerialName("isCapital") val isCapital: Boolean = false
)
