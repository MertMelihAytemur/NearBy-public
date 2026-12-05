package com.mermela.nearby.ui.screens.travel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.discoveries.AssistantDiscoveryDto
import com.mermela.nearby.data.discoveries.AssistantDiscoveryRepository
import com.mermela.nearby.data.trips.AssistantTripRepository
import com.mermela.nearby.data.trips.TripCurationQuestionDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DiscoveryDetailUiState {
    data object Loading : DiscoveryDetailUiState
    data class Loaded(val discovery: AssistantDiscoveryDto) : DiscoveryDetailUiState
    data class Error(val message: String?) : DiscoveryDetailUiState
}

sealed interface ConvertState {
    data object Idle : ConvertState
    data object Converting : ConvertState
    data class NeedsCuration(val questions: List<TripCurationQuestionDto>) : ConvertState
    data class Done(val tripId: String, val filledDays: Int, val requestedDays: Int) : ConvertState
    data class Failed(val message: String?) : ConvertState
}

@HiltViewModel
class DiscoveryDetailViewModel @Inject constructor(
    private val repository: AssistantDiscoveryRepository,
    private val tripRepository: AssistantTripRepository,
    private val guestWall: com.mermela.nearby.core.auth.GuestWallEvents,
) : ViewModel() {

    private val _state = MutableStateFlow<DiscoveryDetailUiState>(DiscoveryDetailUiState.Loading)
    val state: StateFlow<DiscoveryDetailUiState> = _state.asStateFlow()

    private val _convert = MutableStateFlow<ConvertState>(ConvertState.Idle)
    val convert: StateFlow<ConvertState> = _convert.asStateFlow()

    private var loadedDiscoveryId: String? = null

    fun load(discoveryId: String) {
        loadedDiscoveryId = discoveryId
        viewModelScope.launch {
            _state.value = DiscoveryDetailUiState.Loading
            repository.get(discoveryId).fold(
                onSuccess = { _state.value = DiscoveryDetailUiState.Loaded(it) },
                onFailure = { _state.value = DiscoveryDetailUiState.Error(it.message) },
            )
        }
    }

    private var lastDays = 1
    private var lastPace: String? = null
    private var lastStartDate: String? = null

    fun convertToTrip(totalDays: Int, pace: String, startDate: String?) {
        val id = loadedDiscoveryId ?: return
        if (_convert.value is ConvertState.Converting) return
        if (guestWall.isGuest()) {
            guestWall.request(com.mermela.nearby.core.auth.GuestWallAction.CONVERT_DISCOVERY)
            return
        }
        lastDays = totalDays
        lastPace = pace
        lastStartDate = startDate
        viewModelScope.launch {
            _convert.value = ConvertState.Converting
            tripRepository.previewFromDiscovery(id, totalDays, pace).fold(
                onSuccess = { preview ->
                    if (preview.curation.isEmpty()) finalize(id, totalDays, emptyList())
                    else _convert.value = ConvertState.NeedsCuration(preview.curation)
                },
                onFailure = { _convert.value = ConvertState.Failed(it.message) },
            )
        }
    }

    fun resolveByAddingDay() {
        val id = loadedDiscoveryId ?: return
        if (_convert.value !is ConvertState.NeedsCuration) return
        viewModelScope.launch {
            _convert.value = ConvertState.Converting
            finalize(id, lastDays + 1, emptyList())
        }
    }

    fun resolveByDropping() {
        val id = loadedDiscoveryId ?: return
        val state = _convert.value as? ConvertState.NeedsCuration ?: return
        val exclude = state.questions.flatMap { it.placeIds }.distinct()
        viewModelScope.launch {
            _convert.value = ConvertState.Converting
            finalize(id, lastDays, exclude)
        }
    }

    private suspend fun finalize(id: String, totalDays: Int, exclude: List<String>) {
        tripRepository.createV2FromDiscovery(id, totalDays, lastPace, exclude).fold(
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
}
