package com.mermela.nearby.ui.screens.roam

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mapbox.geojson.Point
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.roam.RoamRouteLocalRepository
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import com.mermela.nearby.data.trips.AssistantTripRepository
import com.mermela.nearby.ui.screens.travel.ConvertState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class RoamResultUiState(
    val session: RoamSessionDto? = null,
    val discoveries: List<RoamDiscoveryDto> = emptyList(),
    val routePoints: List<Point> = emptyList(),
    val totalDistanceMeters: Double = 0.0,
    val activeDurationMin: Int = 0,
    val isLoading: Boolean = true,
)

@HiltViewModel
class RoamResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RoamRepository,
    private val routeStore: RoamRouteLocalRepository,
    private val tripRepository: AssistantTripRepository,
) : ViewModel() {

    private val sessionId: String = savedStateHandle.get<String>("sessionId") ?: ""

    private val _state = MutableStateFlow(RoamResultUiState())
    val state: StateFlow<RoamResultUiState> = _state.asStateFlow()

    private val _convert = MutableStateFlow<ConvertState>(ConvertState.Idle)
    val convert: StateFlow<ConvertState> = _convert.asStateFlow()

    init {
        if (sessionId.isNotBlank()) load()
    }

    private var lastTitle = ""
    private var lastDays = 1
    private var lastPace: String? = null
    private var lastStartDate: String? = null

    fun convertToTrip(title: String, totalDays: Int, pace: String, startDate: String?) {
        if (sessionId.isBlank()) return
        if (_convert.value is ConvertState.Converting) return
        lastTitle = title
        lastDays = totalDays
        lastPace = pace
        lastStartDate = startDate
        viewModelScope.launch {
            _convert.value = ConvertState.Converting
            tripRepository.previewFromRoam(sessionId, title, totalDays, pace).fold(
                onSuccess = { preview ->
                    if (preview.curation.isEmpty()) finalize(totalDays, emptyList())
                    else _convert.value = ConvertState.NeedsCuration(preview.curation)
                },
                onFailure = { _convert.value = ConvertState.Failed(it.message) },
            )
        }
    }

    fun resolveByAddingDay() {
        if (_convert.value !is ConvertState.NeedsCuration) return
        viewModelScope.launch {
            _convert.value = ConvertState.Converting
            finalize(lastDays + 1, emptyList())
        }
    }

    fun resolveByDropping() {
        val state = _convert.value as? ConvertState.NeedsCuration ?: return
        val exclude = state.questions.flatMap { it.placeIds }.distinct()
        viewModelScope.launch {
            _convert.value = ConvertState.Converting
            finalize(lastDays, exclude)
        }
    }

    private suspend fun finalize(totalDays: Int, exclude: List<String>) {
        tripRepository.createV2FromRoam(sessionId, lastTitle, totalDays, lastPace, exclude).fold(
            onSuccess = {
                lastStartDate?.let { sd -> tripRepository.patch(it.trip.id, startDate = sd) }
                _convert.value = ConvertState.Done(it.trip.id, it.trip.days.size, totalDays)
            },
            onFailure = { _convert.value = ConvertState.Failed(it.message) },
        )
    }

    fun resetConvert() {
        _convert.value = ConvertState.Idle
    }

    private fun load() {
        viewModelScope.launch {
            val points = runCatching { routeStore.getPoints(sessionId) }.getOrDefault(emptyList())
            val pts = points.map { Point.fromLngLat(it.lng, it.lat) }
            val durationMin = if (points.size >= 2) {
                ((points.last().tsMillis - points.first().tsMillis) / 60_000L).toInt().coerceAtLeast(0)
            } else 0
            val local = runCatching { routeStore.getDiscoveries(sessionId) }.getOrDefault(emptyList())
                .filter { it.lat != null && it.lng != null }
            _state.update {
                it.copy(
                    routePoints = pts,
                    totalDistanceMeters = totalDistanceMeters(pts),
                    activeDurationMin = durationMin,
                    discoveries = local,
                )
            }
            repository.timeline(sessionId)
                .onSuccess { resp ->
                    val server = resp.discoveries.filter { d -> d.lat != null && d.lng != null }
                    if (server.isNotEmpty()) {
                        runCatching { routeStore.saveDiscoveries(sessionId, resp.discoveries) }
                    }
                    _state.update {
                        it.copy(
                            session = resp.session,
                            discoveries = if (server.isNotEmpty()) server else local,
                            isLoading = false,
                        )
                    }
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.result] timeline failed sid=$sessionId")
                    _state.update { it.copy(isLoading = false) }
                }
        }
    }

    private fun totalDistanceMeters(points: List<Point>): Double {
        if (points.size < 2) return 0.0
        var sum = 0.0
        for (i in 1 until points.size) {
            sum += haversine(
                points[i - 1].latitude(), points[i - 1].longitude(),
                points[i].latitude(), points[i].longitude(),
            )
        }
        return sum
    }

    private fun haversine(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2.0)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
