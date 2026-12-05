package com.mermela.nearby.ui.screens.travel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.trips.AssistantTripDto
import com.mermela.nearby.data.trips.AssistantTripRepository
import com.mermela.nearby.data.trips.TripStopDto
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.repository.DirectionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface TripDetailUiState {
    data object Loading : TripDetailUiState
    data class Loaded(
        val trip: AssistantTripDto,
        val selectedStopIndex: Int? = null,
        val highlightFlash: Int = 0,
        val dayRoutes: Map<Int, List<LatLng>> = emptyMap(),
    ) : TripDetailUiState
    data class Error(val message: String?) : TripDetailUiState
}

sealed interface TripSearchState {
    data object Idle : TripSearchState
    data class Loading(val type: String) : TripSearchState
    data class Ready(val type: String, val rawJson: String) : TripSearchState
    data object NeedsDate : TripSearchState
    data class Failed(val type: String) : TripSearchState
    data class FlightPicker(
        val prefill: com.mermela.nearby.data.trips.FlightPrefillResponseDto,
    ) : TripSearchState
}

@HiltViewModel
class TripDetailViewModel @Inject constructor(
    private val repository: AssistantTripRepository,
    private val directionsRepository: DirectionsRepository,
    private val locationRepository: com.mermela.nearby.domain.repository.LocationRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<TripDetailUiState>(TripDetailUiState.Loading)
    val state: StateFlow<TripDetailUiState> = _state.asStateFlow()

    private val _search = MutableStateFlow<TripSearchState>(TripSearchState.Idle)
    val search: StateFlow<TripSearchState> = _search.asStateFlow()

    private val _startConfirm = MutableStateFlow<String?>(null)
    val startConfirm: StateFlow<String?> = _startConfirm.asStateFlow()

    fun load(tripId: String) {
        viewModelScope.launch {
            _state.value = TripDetailUiState.Loading
            repository.get(tripId).fold(
                onSuccess = { trip ->
                    _state.value = TripDetailUiState.Loaded(trip)
                    fetchDirections(trip)
                },
                onFailure = { _state.value = TripDetailUiState.Error(it.message) },
            )
        }
    }


    fun selectStop(index: Int?) {
        val current = _state.value as? TripDetailUiState.Loaded ?: return
        _state.value = current.copy(
            selectedStopIndex = index,
            highlightFlash = current.highlightFlash + 1,
        )
    }

    /**
     * Start request: if another trip is already active, surface a confirm
     * (its title) so the user can choose to stop it; otherwise start directly.
     */
    fun requestStartTrip() {
        val tripId = (_state.value as? TripDetailUiState.Loaded)?.trip?.id ?: return
        viewModelScope.launch {
            val active = repository.list().getOrNull()
                ?.firstOrNull { it.status == "active" && it.id != tripId }
            if (active != null) {
                _startConfirm.value = active.title
            } else {
                doStartTrip(tripId)
            }
        }
    }

    fun confirmStartTrip() {
        val tripId = (_state.value as? TripDetailUiState.Loaded)?.trip?.id ?: return
        _startConfirm.value = null
        viewModelScope.launch { doStartTrip(tripId) }
    }

    fun dismissStartConfirm() {
        _startConfirm.value = null
    }

    private suspend fun doStartTrip(tripId: String) {
        val today = java.time.LocalDate.now().toString()
        repository.startTrip(tripId, today).onSuccess { replaceTrip(it) }
    }

    fun stopTrip() {
        val tripId = (_state.value as? TripDetailUiState.Loaded)?.trip?.id ?: return
        viewModelScope.launch {
            repository.stopTrip(tripId).onSuccess { replaceTrip(it) }
        }
    }

    fun setStartDate(date: String) {
        val tripId = (_state.value as? TripDetailUiState.Loaded)?.trip?.id ?: return
        viewModelScope.launch {
            repository.patch(tripId, startDate = date).onSuccess { replaceTrip(it) }
        }
    }

    private fun patchStatus(status: String) {
        val tripId = (_state.value as? TripDetailUiState.Loaded)?.trip?.id ?: return
        viewModelScope.launch {
            repository.patch(tripId, status = status).onSuccess { replaceTrip(it) }
        }
    }

    fun toggleStopVisited(dayIndex: Int, stopIndex: Int) {
        val current = _state.value as? TripDetailUiState.Loaded ?: return
        val trip = current.trip
        val day = trip.days.getOrNull(dayIndex) ?: return
        val stop = day.stops.getOrNull(stopIndex) ?: return
        val target = !stop.visited
        val newStops = day.stops.toMutableList().also { it[stopIndex] = it[stopIndex].copy(visited = target) }
        val newDays = trip.days.toMutableList().also { it[dayIndex] = day.copy(stops = newStops) }
        _state.value = current.copy(trip = trip.copy(days = newDays)) // optimistic
        viewModelScope.launch {
            repository.setStopVisited(trip.id, dayIndex, stopIndex, target).fold(
                onSuccess = { updated ->
                    replaceTrip(updated)
                    val allVisited = updated.spotCount > 0 && updated.visitedCount == updated.spotCount
                    when {
                        allVisited && updated.status != "completed" ->
                            repository.patch(updated.id, status = "completed").onSuccess { replaceTrip(it) }
                        !allVisited && updated.status == "completed" ->
                            repository.patch(updated.id, status = "active").onSuccess { replaceTrip(it) }
                    }
                },
                onFailure = { load(trip.id) },
            )
        }
    }

    fun searchFlights() {
        val trip = (_state.value as? TripDetailUiState.Loaded)?.trip ?: return
        if (trip.startDate.isNullOrBlank()) {
            _search.value = TripSearchState.NeedsDate; return
        }
        if (_search.value is TripSearchState.Loading) return
        viewModelScope.launch {
            _search.value = TripSearchState.Loading("flight")
            val loc = locationRepository.getLastKnownLocation().getOrNull()
            val country = com.mermela.nearby.core.language.resolvedAppCountryCode(null)
            repository.flightPrefill(trip.id, loc?.latitude, loc?.longitude, country).fold(
                onSuccess = { _search.value = TripSearchState.FlightPicker(it) },
                onFailure = { _search.value = TripSearchState.Failed("flight") },
            )
        }
    }

    fun searchFlightsWith(origin: String, dest: String) {
        val trip = (_state.value as? TripDetailUiState.Loaded)?.trip ?: return
        if (_search.value is TripSearchState.Loading) return
        viewModelScope.launch {
            _search.value = TripSearchState.Loading("flight")
            repository.searchTripFlights(trip.id, origin = origin, dest = dest).fold(
                onSuccess = { _search.value = TripSearchState.Ready("flight", it) },
                onFailure = { _search.value = TripSearchState.Failed("flight") },
            )
        }
    }

    suspend fun airportsFor(country: String): List<com.mermela.nearby.data.trips.AirportOptionDto> =
        repository.airportsByCountry(country).getOrDefault(emptyList())

    fun searchHotels() {
        val trip = (_state.value as? TripDetailUiState.Loaded)?.trip ?: return
        if (trip.startDate.isNullOrBlank()) {
            _search.value = TripSearchState.NeedsDate; return
        }
        if (_search.value is TripSearchState.Loading) return
        viewModelScope.launch {
            _search.value = TripSearchState.Loading("hotel")
            repository.searchTripHotels(trip.id).fold(
                onSuccess = { _search.value = TripSearchState.Ready("hotel", it) },
                onFailure = { _search.value = TripSearchState.Failed("hotel") },
            )
        }
    }

    fun dismissSearch() {
        _search.value = TripSearchState.Idle
        val tripId = (_state.value as? TripDetailUiState.Loaded)?.trip?.id ?: return
        viewModelScope.launch {
            repository.get(tripId).onSuccess { replaceTrip(it) }
        }
    }

    fun deleteBooking(bookingId: String) {
        val current = _state.value as? TripDetailUiState.Loaded ?: return
        val trip = current.trip
        _state.value = current.copy(
            trip = trip.copy(bookings = trip.bookings.filterNot { it.id == bookingId }),
        )
        viewModelScope.launch {
            repository.deleteBooking(trip.id, bookingId).onFailure { load(trip.id) }
        }
    }

    private fun replaceTrip(trip: AssistantTripDto) {
        val current = _state.value as? TripDetailUiState.Loaded ?: return
        val merged = if (trip.bookings.isEmpty()) trip.copy(bookings = current.trip.bookings) else trip
        _state.value = current.copy(trip = merged)
    }

    private fun fetchDirections(trip: AssistantTripDto) {
        viewModelScope.launch {
            val perDay = mutableMapOf<Int, List<LatLng>>()
            trip.days.forEachIndexed { dayIdx, day ->
                val pts = day.stops.mapNotNull { s ->
                    val la = s.latitude; val ln = s.longitude
                    if (la != null && ln != null) LatLng(la, ln) else null
                }
                if (pts.size < 2) {
                    perDay[dayIdx] = pts
                    return@forEachIndexed
                }
                // Pair-wise — every consecutive stop pair gets its own
                // direction call. Each leg ends exactly at the next stop, so
                // the route never loops back to a previous point. Whatever
                // round-trip behavior the older v1 plumbing produced is
                // bypassed here because we hand the API explicit (origin,
                // destination) pairs with no waypoints.
                val acc = mutableListOf<LatLng>()
                acc += pts.first()
                for (i in 1 until pts.size) {
                    val origin = pts[i - 1]
                    val dest = pts[i]
                    val rawLeg = runCatching {
                        directionsRepository.getRoute(origin, dest, emptyList())
                            .getOrNull()?.polylinePoints
                    }.getOrNull()
                    val trimmed = if (!rawLeg.isNullOrEmpty()) {
                        // Drop the duplicate origin point if the backend
                        // returned [origin, …, dest] (which it does for the
                        // first leg of a trip and again at every hand-off).
                        val first = rawLeg.first()
                        val dropFirst = first.latitude == origin.latitude &&
                            first.longitude == origin.longitude
                        if (dropFirst) rawLeg.drop(1) else rawLeg
                    } else listOf(dest)
                    acc += trimmed
                }
                perDay[dayIdx] = acc
                val snapshot = _state.value
                if (snapshot is TripDetailUiState.Loaded) {
                    _state.value = snapshot.copy(dayRoutes = perDay.toMap())
                }
            }
        }
    }
}

private fun TripStopDto.toLatLngOrNull(): LatLng? {
    val la = latitude; val ln = longitude
    return if (la != null && ln != null) LatLng(la, ln) else null
}
