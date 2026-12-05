package com.mermela.nearby.data.trips

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Domain wrapper over [AssistantTripApi]. Returns [Result] so surfaces can
 * render an error state without try/catch in composables.
 */
interface AssistantTripRepository {
    suspend fun list(): Result<List<TripListItemDto>>
    suspend fun get(id: String): Result<AssistantTripDto>
    suspend fun delete(id: String): Result<Unit>
    suspend fun previewFromDiscovery(discoveryId: String, totalDays: Int, pace: String?): Result<TripPreviewResponseDto>
    suspend fun previewFromRoam(sessionId: String, title: String, totalDays: Int, pace: String?): Result<TripPreviewResponseDto>
    suspend fun createV2FromDiscovery(discoveryId: String, totalDays: Int, pace: String?, excludePlaceIds: List<String>): Result<TripCreateV2ResponseDto>
    suspend fun createV2FromRoam(sessionId: String, title: String, totalDays: Int, pace: String?, excludePlaceIds: List<String>): Result<TripCreateV2ResponseDto>
    suspend fun patch(id: String, status: String? = null, startDate: String? = null, partySize: Int? = null): Result<AssistantTripDto>
    suspend fun startTrip(id: String, startDate: String): Result<AssistantTripDto>
    suspend fun stopTrip(id: String): Result<AssistantTripDto>
    suspend fun setStopVisited(id: String, dayIndex: Int, stopIndex: Int, visited: Boolean): Result<AssistantTripDto>
    suspend fun addBooking(id: String, request: AddBookingRequestDto): Result<TripBookingDto>
    suspend fun deleteBooking(id: String, bookingId: String): Result<Unit>
    suspend fun searchTripFlights(id: String, lat: Double? = null, lng: Double? = null, origin: String? = null, dest: String? = null): Result<String>
    suspend fun searchTripHotels(id: String): Result<String>
    suspend fun flightPrefill(id: String, lat: Double?, lng: Double?, originCountry: String?): Result<FlightPrefillResponseDto>
    suspend fun airportsByCountry(country: String): Result<List<AirportOptionDto>>
    suspend fun airportCountries(): Result<List<String>>
    suspend fun airportPrefill(origin: String?, dest: String?, originCountry: String?, lat: Double? = null, lng: Double? = null): Result<FlightPrefillResponseDto>
}

@Singleton
class AssistantTripRepositoryImpl @Inject constructor(
    private val api: AssistantTripApi,
) : AssistantTripRepository {

    override suspend fun list(): Result<List<TripListItemDto>> = runCatching {
        api.list().trips
    }

    override suspend fun get(id: String): Result<AssistantTripDto> = runCatching {
        api.get(id)
    }

    override suspend fun delete(id: String): Result<Unit> = runCatching {
        api.delete(id)
    }

    override suspend fun previewFromDiscovery(discoveryId: String, totalDays: Int, pace: String?): Result<TripPreviewResponseDto> = runCatching {
        api.previewFromDiscovery(discoveryId, FromDiscoveryRequestDto(totalDays = totalDays, pace = pace))
    }

    override suspend fun previewFromRoam(sessionId: String, title: String, totalDays: Int, pace: String?): Result<TripPreviewResponseDto> = runCatching {
        api.previewFromRoam(sessionId, FromRoamRequestDto(totalDays = totalDays, title = title, pace = pace))
    }

    override suspend fun createV2FromDiscovery(discoveryId: String, totalDays: Int, pace: String?, excludePlaceIds: List<String>): Result<TripCreateV2ResponseDto> = runCatching {
        api.createV2FromDiscovery(discoveryId, FromDiscoveryRequestDto(totalDays = totalDays, pace = pace, excludePlaceIds = excludePlaceIds))
    }

    override suspend fun createV2FromRoam(sessionId: String, title: String, totalDays: Int, pace: String?, excludePlaceIds: List<String>): Result<TripCreateV2ResponseDto> = runCatching {
        api.createV2FromRoam(sessionId, FromRoamRequestDto(totalDays = totalDays, title = title, pace = pace, excludePlaceIds = excludePlaceIds))
    }

    override suspend fun patch(id: String, status: String?, startDate: String?, partySize: Int?): Result<AssistantTripDto> = runCatching {
        api.patch(id, TripPatchRequestDto(status = status, startDate = startDate, partySize = partySize))
    }

    override suspend fun startTrip(id: String, startDate: String): Result<AssistantTripDto> = runCatching {
        api.start(id, TripStartRequestDto(startDate = startDate))
    }

    override suspend fun stopTrip(id: String): Result<AssistantTripDto> = runCatching {
        api.stop(id)
    }

    override suspend fun setStopVisited(id: String, dayIndex: Int, stopIndex: Int, visited: Boolean): Result<AssistantTripDto> = runCatching {
        api.setStopVisited(id, StopVisitedRequestDto(dayIndex = dayIndex, stopIndex = stopIndex, visited = visited))
    }

    override suspend fun addBooking(id: String, request: AddBookingRequestDto): Result<TripBookingDto> = runCatching {
        api.addBooking(id, request)
    }

    override suspend fun deleteBooking(id: String, bookingId: String): Result<Unit> = runCatching {
        api.deleteBooking(id, bookingId)
    }

    override suspend fun searchTripFlights(id: String, lat: Double?, lng: Double?, origin: String?, dest: String?): Result<String> = runCatching {
        api.searchTripFlights(id, lat, lng, origin, dest).string()
    }

    override suspend fun searchTripHotels(id: String): Result<String> = runCatching {
        api.searchTripHotels(id).string()
    }

    override suspend fun flightPrefill(id: String, lat: Double?, lng: Double?, originCountry: String?): Result<FlightPrefillResponseDto> = runCatching {
        api.flightPrefill(id, lat, lng, originCountry)
    }

    override suspend fun airportsByCountry(country: String): Result<List<AirportOptionDto>> = runCatching {
        api.airportsByCountry(country).airports
    }

    override suspend fun airportCountries(): Result<List<String>> = runCatching {
        api.airportCountries().countries
    }

    override suspend fun airportPrefill(origin: String?, dest: String?, originCountry: String?, lat: Double?, lng: Double?): Result<FlightPrefillResponseDto> = runCatching {
        api.airportPrefill(origin, dest, originCountry, lat, lng)
    }
}
