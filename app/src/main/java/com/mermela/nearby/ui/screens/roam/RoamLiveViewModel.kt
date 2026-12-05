package com.mermela.nearby.ui.screens.roam

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mapbox.geojson.Point
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.roam.RoamRouteLocalRepository
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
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

data class RoamLiveUiState(
    val session: RoamSessionDto? = null,
    val discoveries: List<RoamDiscoveryDto> = emptyList(),
    val routePoints: List<Point> = emptyList(),
    val totalDistanceMeters: Double = 0.0,
)

@HiltViewModel
class RoamLiveViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RoamRepository,
    private val routeStore: RoamRouteLocalRepository,
) : ViewModel() {

    val sessionId: String = savedStateHandle.get<String>("sessionId") ?: ""

    private val _state = MutableStateFlow(RoamLiveUiState())
    val state: StateFlow<RoamLiveUiState> = _state.asStateFlow()

    init {
        if (sessionId.isNotBlank()) {
            observeRoute()
            refreshDiscoveries()
            startDiscoveryPolling()
        }
    }

    private fun observeRoute() {
        viewModelScope.launch {
            routeStore.observePoints(sessionId).collect { points ->
                val pts = points.map { Point.fromLngLat(it.lng, it.lat) }
                _state.update {
                    it.copy(
                        routePoints = pts,
                        totalDistanceMeters = totalDistanceMeters(pts),
                    )
                }
            }
        }
    }

    fun refreshDiscoveries() {
        if (sessionId.isBlank()) return
        viewModelScope.launch {
            repository.timeline(sessionId)
                .onSuccess { resp ->
                    _state.update {
                        it.copy(
                            session = resp.session,
                            discoveries = resp.discoveries.filter { d -> d.lat != null && d.lng != null },
                        )
                    }
                }
                .onFailure { Timber.w(it, "[roam.live] timeline failed sid=$sessionId") }
        }
    }

    private fun startDiscoveryPolling() {
        viewModelScope.launch {
            while (true) {
                delay(POLL_INTERVAL_MS)
                refreshDiscoveries()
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

    companion object {
        private const val POLL_INTERVAL_MS = 30_000L
    }
}
