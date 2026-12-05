package com.mermela.nearby.ui.screens.travel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.discoveries.AssistantDiscoveryRepository
import com.mermela.nearby.data.discoveries.DiscoveryListItemDto
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.roam.RoamRouteLocalRepository
import com.mermela.nearby.data.roam.RoamSessionNameStore
import com.mermela.nearby.data.trips.AssistantTripRepository
import com.mermela.nearby.data.trips.TripBookingDto
import com.mermela.nearby.data.trips.TripListItemDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RoamSessionUi(
    val session: RoamSessionDto,
    val displayName: String?,
    val distanceMeters: Double,
    val durationMinutes: Int,
)

sealed interface TravelLibraryUiState {
    data object Loading : TravelLibraryUiState
    data class Loaded(
        val trips: List<TripListItemDto>,
        val discoveries: List<DiscoveryListItemDto>,
        val activeRoam: RoamSessionDto? = null,
        val roamSessions: List<RoamSessionUi> = emptyList(),
        val upcomingBookings: List<TripBookingDto> = emptyList(),
    ) : TravelLibraryUiState {
        val isEmpty: Boolean
            get() = trips.isEmpty() && discoveries.isEmpty() && activeRoam == null && roamSessions.isEmpty()
    }
    data class Error(val message: String?) : TravelLibraryUiState
}

@HiltViewModel
class TravelLibraryViewModel @Inject constructor(
    private val tripRepo: AssistantTripRepository,
    private val discoveryRepo: AssistantDiscoveryRepository,
    private val roamRepo: RoamRepository,
    private val roamLocal: RoamRouteLocalRepository,
    private val roamNames: RoamSessionNameStore,
) : ViewModel() {

    private val _state = MutableStateFlow<TravelLibraryUiState>(TravelLibraryUiState.Loading)
    val state: StateFlow<TravelLibraryUiState> = _state.asStateFlow()

    init { load() }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.value = TravelLibraryUiState.Loading
            val trips = async { tripRepo.list() }
            val discoveries = async { discoveryRepo.list() }
            val active = async { runCatching { roamRepo.activeSession().getOrNull() }.getOrNull() }
            val sessions = async { runCatching { roamRepo.listSessions(limit = 6).getOrDefault(emptyList()) }.getOrDefault(emptyList()) }
            val tripsResult = trips.await()
            val discoveriesResult = discoveries.await()
            val activeRoam = active.await()
            val roamUi = sessions.await()
                .filter { it.status != "active" }
                .map { s ->
                    val route = runCatching { roamLocal.getRoute(s.id) }.getOrNull()
                    val walkedMin = route?.completedAtMillis?.let { done ->
                        ((done - route.startedAtMillis) / 60_000L).toInt().coerceAtLeast(1)
                    }
                    RoamSessionUi(
                        session = s,
                        displayName = roamNames.getName(s.id),
                        distanceMeters = route?.totalDistanceMeters ?: 0.0,
                        durationMinutes = walkedMin ?: s.plannedDurationMin,
                    )
                }
            // If BOTH fail surface an error; otherwise show whatever loaded.
            if (tripsResult.isFailure && discoveriesResult.isFailure) {
                if (!silent) {
                    _state.value = TravelLibraryUiState.Error(
                        tripsResult.exceptionOrNull()?.message
                            ?: discoveriesResult.exceptionOrNull()?.message
                    )
                }
            } else {
                val loadedTrips = tripsResult.getOrDefault(emptyList())
                val upcomingId = upcomingTripId(loadedTrips)
                val prev = _state.value as? TravelLibraryUiState.Loaded
                val seeded = if (upcomingId != null && prev != null && upcomingTripId(prev.trips) == upcomingId) {
                    prev.upcomingBookings
                } else {
                    emptyList()
                }
                _state.value = TravelLibraryUiState.Loaded(
                    trips = loadedTrips,
                    discoveries = discoveriesResult.getOrDefault(emptyList()),
                    activeRoam = activeRoam,
                    roamSessions = roamUi,
                    upcomingBookings = seeded,
                )
                if (upcomingId != null) {
                    val bookings = tripRepo.get(upcomingId).getOrNull()?.bookings.orEmpty()
                    val cur = _state.value
                    if (cur is TravelLibraryUiState.Loaded && upcomingTripId(cur.trips) == upcomingId) {
                        _state.value = cur.copy(upcomingBookings = bookings)
                    }
                }
            }
        }
    }

    private fun upcomingTripId(trips: List<TripListItemDto>): String? =
        trips.firstOrNull { it.status == "active" }?.id
            ?: trips.firstOrNull { it.status == "planned" && it.startDate != null }?.id

    fun deleteTrip(tripId: String) {
        viewModelScope.launch {
            val current = _state.value
            if (current is TravelLibraryUiState.Loaded) {
                _state.value = current.copy(trips = current.trips.filterNot { it.id == tripId })
            }
            tripRepo.delete(tripId)
        }
    }

    fun deleteDiscovery(discoveryId: String) {
        viewModelScope.launch {
            val current = _state.value
            if (current is TravelLibraryUiState.Loaded) {
                _state.value = current.copy(discoveries = current.discoveries.filterNot { it.id == discoveryId })
            }
            discoveryRepo.delete(discoveryId)
        }
    }
}
