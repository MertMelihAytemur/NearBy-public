package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DTOs for travel search results (flights, hotels, explore).
 */

@Serializable
data class TravelFlightOptionDto(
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
    @SerialName("departureToken") val departureToken: String? = null,
    @SerialName("segments") val segments: List<TravelFlightSegmentDto> = emptyList(),
    @SerialName("layovers") val layovers: List<TravelFlightLayoverDto> = emptyList(),
    @SerialName("emissions") val emissions: TravelFlightEmissionsDto? = null,
    @SerialName("extensions") val extensions: List<String> = emptyList(),
    @SerialName("bagsSummary") val bagsSummary: String? = null
)

@Serializable
data class TravelFlightSegmentDto(
    @SerialName("airline") val airline: String,
    @SerialName("airlineLogo") val airlineLogo: String? = null,
    @SerialName("flightNumber") val flightNumber: String,
    @SerialName("departureAirportCode") val departureAirportCode: String = "",
    @SerialName("departureAirportName") val departureAirportName: String = "",
    @SerialName("arrivalAirportCode") val arrivalAirportCode: String = "",
    @SerialName("arrivalAirportName") val arrivalAirportName: String = "",
    @SerialName("departureTime") val departureTime: String = "",
    @SerialName("arrivalTime") val arrivalTime: String = "",
    @SerialName("durationMinutes") val durationMinutes: Int = 0,
    @SerialName("airplane") val airplane: String? = null,
    @SerialName("extensions") val extensions: List<String> = emptyList()
)

@Serializable
data class TravelFlightLayoverDto(
    @SerialName("airportCode") val airportCode: String = "",
    @SerialName("airportName") val airportName: String = "",
    @SerialName("durationMinutes") val durationMinutes: Int = 0,
    @SerialName("overnight") val overnight: Boolean = false
)

@Serializable
data class TravelFlightEmissionsDto(
    @SerialName("thisFlightGrams") val thisFlightGrams: Int? = null,
    @SerialName("typicalForRouteGrams") val typicalForRouteGrams: Int? = null,
    @SerialName("differencePercent") val differencePercent: Int? = null
)

@Serializable
data class AirportSearchSuggestionDto(
    @SerialName("airportCode") val airportCode: String,
    @SerialName("airportName") val airportName: String
)

@Serializable
data class AirportSearchResponseDto(
    @SerialName("airports") val airports: List<AirportSearchSuggestionDto>
)

@Serializable
data class TravelFlightsSearchRequestDto(
    @SerialName("originAirportCode") val originAirportCode: String? = null,
    @SerialName("destinationAirportCode") val destinationAirportCode: String? = null,
    @SerialName("tripType") val tripType: String = "ONE_WAY",
    @SerialName("outboundDate") val outboundDate: String? = null,
    @SerialName("returnDate") val returnDate: String? = null,
    @SerialName("travelClass") val travelClass: String? = null,
    @SerialName("locale") val locale: TravelFlightLocaleRequestDto? = null,
    @SerialName("passengers") val passengers: TravelFlightPassengersRequestDto = TravelFlightPassengersRequestDto(),
    @SerialName("sortBy") val sortBy: String? = null,
    @SerialName("filters") val filters: TravelFlightFiltersRequestDto? = null,
    @SerialName("advanced") val advanced: TravelFlightAdvancedRequestDto? = null,
    @SerialName("multiCitySegments") val multiCitySegments: List<TravelFlightSegmentRequestDto> = emptyList(),
    @SerialName("departureToken") val departureToken: String? = null,
    @SerialName("bookingToken") val bookingToken: String? = null,
    @SerialName("noCache") val noCache: Boolean = false
)

@Serializable
data class TravelFlightLocaleRequestDto(
    @SerialName("language") val language: String? = null,
    @SerialName("country") val country: String? = null,
    @SerialName("currency") val currency: String? = null
)

@Serializable
data class TravelFlightPassengersRequestDto(
    @SerialName("adults") val adults: Int = 1,
    @SerialName("children") val children: Int = 0,
    @SerialName("infantsInSeat") val infantsInSeat: Int = 0,
    @SerialName("infantsOnLap") val infantsOnLap: Int = 0
)

@Serializable
data class TravelFlightFiltersRequestDto(
    @SerialName("stops") val stops: Int? = null,
    @SerialName("includeAirlines") val includeAirlines: List<String> = emptyList(),
    @SerialName("excludeAirlines") val excludeAirlines: List<String> = emptyList(),
    @SerialName("bags") val bags: Int? = null,
    @SerialName("maxPrice") val maxPrice: Int? = null,
    @SerialName("outboundTimes") val outboundTimes: String? = null,
    @SerialName("returnTimes") val returnTimes: String? = null,
    @SerialName("emissions") val emissions: String? = null,
    @SerialName("layoverDuration") val layoverDuration: String? = null,
    @SerialName("excludeConnectingAirports") val excludeConnectingAirports: List<String> = emptyList(),
    @SerialName("maxDurationMinutes") val maxDurationMinutes: Int? = null
)

@Serializable
data class TravelFlightAdvancedRequestDto(
    @SerialName("showHidden") val showHidden: Boolean = false,
    @SerialName("excludeBasic") val excludeBasic: Boolean = false,
    @SerialName("deepSearch") val deepSearch: Boolean = false
)

@Serializable
data class TravelFlightSegmentRequestDto(
    @SerialName("originAirportCode") val originAirportCode: String,
    @SerialName("destinationAirportCode") val destinationAirportCode: String,
    @SerialName("date") val date: String,
    @SerialName("times") val times: String? = null
)

@Serializable
data class TravelHotelOptionDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("propertyToken") val propertyToken: String? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("images") val images: List<String> = emptyList(),
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviewsCount") val reviewsCount: Int = 0,
    @SerialName("pricePerNightFormatted") val pricePerNightFormatted: String,
    @SerialName("totalPriceFormatted") val totalPriceFormatted: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("address") val address: String? = null,
    @SerialName("checkInTime") val checkInTime: String? = null,
    @SerialName("checkOutTime") val checkOutTime: String? = null,
    @SerialName("nearbyAirportName") val nearbyAirportName: String? = null,
    @SerialName("nearbyAirportTravelTime") val nearbyAirportTravelTime: String? = null,
    @SerialName("bookingUrl") val bookingUrl: String? = null,
    @SerialName("propertyDetailsUrl") val propertyDetailsUrl: String? = null,
    @SerialName("reviewsUrl") val reviewsUrl: String? = null,
    @SerialName("amenities") val amenities: List<String> = emptyList()
)

@Serializable
data class TravelExploreDestinationDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("flightPriceFormatted") val flightPriceFormatted: String? = null,
    @SerialName("travelTimeRaw") val travelTimeRaw: String? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("countryCode") val countryCode: String? = null,
    @SerialName("airportCode") val airportCode: String? = null
)

// Response Wrappers

@Serializable
data class TravelExploreResponseDto(
    @SerialName("destinations") val destinations: List<TravelExploreDestinationDto>
)

@Serializable
data class TravelFlightsResponseDto(
    @SerialName("bestFlights") val bestFlights: List<TravelFlightOptionDto>,
    @SerialName("otherFlights") val otherFlights: List<TravelFlightOptionDto> = emptyList()
)

@Serializable
data class TravelHotelsResponseDto(
    @SerialName("properties") val properties: List<TravelHotelOptionDto>
)
