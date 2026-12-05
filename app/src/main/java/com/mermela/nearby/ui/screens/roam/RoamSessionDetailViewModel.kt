package com.mermela.nearby.ui.screens.roam

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mapbox.geojson.Point
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.roam.RoamRouteLocalRepository
import com.mermela.nearby.data.roam.RoamSessionNameStore
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class RoamSessionDetailUiState(
    val session: RoamSessionDto? = null,
    val discoveries: List<RoamDiscoveryDto> = emptyList(),
    val routePoints: List<Point> = emptyList(),
    val name: String? = null,
    val isLoading: Boolean = false,
    val isDeleting: Boolean = false,
    val errored: Boolean = false,
)

@HiltViewModel
class RoamSessionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RoamRepository,
    private val routeStore: RoamRouteLocalRepository,
    private val nameStore: RoamSessionNameStore,
) : ViewModel() {

    private val sessionId: String =
        savedStateHandle.get<String>("sessionId") ?: ""

    private val _state = MutableStateFlow(RoamSessionDetailUiState())
    val state: StateFlow<RoamSessionDetailUiState> = _state.asStateFlow()

    init {
        if (sessionId.isNotBlank()) refresh()
    }

    fun refresh() {
        if (sessionId.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errored = false, name = nameStore.getName(sessionId)) }
            val points = runCatching { routeStore.getPoints(sessionId) }.getOrDefault(emptyList())
            val local = runCatching { routeStore.getDiscoveries(sessionId) }.getOrDefault(emptyList())
                .filter { d -> d.lat != null && d.lng != null }
            _state.update {
                it.copy(routePoints = points.map { p -> Point.fromLngLat(p.lng, p.lat) }, discoveries = local)
            }
            repository.timeline(sessionId)
                .onSuccess { response ->
                    val server = response.discoveries.filter { d -> d.lat != null && d.lng != null }
                    if (server.isNotEmpty()) {
                        runCatching { routeStore.saveDiscoveries(sessionId, response.discoveries) }
                    }
                    _state.update {
                        it.copy(
                            session = response.session,
                            discoveries = if (server.isNotEmpty()) server else local,
                            isLoading = false,
                        )
                    }
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.session-detail] fetch failed sid=$sessionId")
                    _state.update { it.copy(isLoading = false, errored = true) }
                }
        }
    }

    fun rename(name: String) {
        if (sessionId.isBlank()) return
        nameStore.setName(sessionId, name)
        _state.update { it.copy(name = nameStore.getName(sessionId)) }
    }

    fun deleteSession(onDone: (Boolean) -> Unit) {
        if (sessionId.isBlank()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isDeleting = true) }
            repository.deleteSession(sessionId)
                .onSuccess {
                    runCatching { routeStore.deleteRoute(sessionId) }
                    nameStore.remove(sessionId)
                    _state.update {
                        it.copy(
                            isDeleting = false,
                            session = null,
                            discoveries = emptyList(),
                        )
                    }
                    onDone(true)
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.session-detail] delete failed")
                    _state.update { it.copy(isDeleting = false) }
                    onDone(false)
                }
        }
    }
}
