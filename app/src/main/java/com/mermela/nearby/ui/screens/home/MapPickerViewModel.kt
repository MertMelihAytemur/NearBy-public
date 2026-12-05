package com.mermela.nearby.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.repository.AutocompletePrediction
import com.mermela.nearby.domain.usecase.GetAutocompleteSuggestionsUseCase
import com.mermela.nearby.domain.usecase.GetPlaceCoordinatesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MapPickerUiState(
    val query: String = "",
    val locationSuggestions: List<AutocompletePrediction> = emptyList(),
    val isLoadingLocationSuggestions: Boolean = false
)

sealed interface MapPickerEffect {
    data class MoveCameraToLocation(
        val latitude: Double,
        val longitude: Double,
        val locationName: String,
        val locationSubtitle: String?
    ) : MapPickerEffect

    data class ShowSnackbar(val message: String) : MapPickerEffect
}

@HiltViewModel
class MapPickerViewModel @Inject constructor(
    private val getAutocompleteSuggestionsUseCase: GetAutocompleteSuggestionsUseCase,
    private val getPlaceCoordinatesUseCase: GetPlaceCoordinatesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapPickerUiState())
    val uiState = _uiState.asStateFlow()

    private val _effect = Channel<MapPickerEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var autocompleteJob: Job? = null

    fun onQueryChanged(query: String, biasLocation: LatLng?) {
        _uiState.update { it.copy(query = query) }
        autocompleteJob?.cancel()

        if (query.trim().length < 2) {
            _uiState.update { it.copy(locationSuggestions = emptyList(), isLoadingLocationSuggestions = false) }
            return
        }

        autocompleteJob = viewModelScope.launch {
            delay(350)
            fetchLocationSuggestions(query.trim(), biasLocation)
        }
    }

    fun onSuggestionSelected(prediction: AutocompletePrediction) {
        autocompleteJob?.cancel()
        _uiState.update {
            it.copy(
                query = prediction.primaryText,
                locationSuggestions = emptyList(),
                isLoadingLocationSuggestions = false
            )
        }

        val inlineCoordinates = prediction.latitude?.let { latitude ->
            prediction.longitude?.let { longitude ->
                LatLng(latitude, longitude)
            }
        }

        if (inlineCoordinates != null) {
            emitMoveCameraEffect(
                latitude = inlineCoordinates.latitude,
                longitude = inlineCoordinates.longitude,
                locationName = prediction.primaryText,
                locationSubtitle = prediction.secondaryText.takeIf { it.isNotBlank() }
            )
            return
        }

        viewModelScope.launch {
            getPlaceCoordinatesUseCase(prediction.placeId)
                .onSuccess { coordinates ->
                    emitMoveCameraEffect(
                        latitude = coordinates.latitude,
                        longitude = coordinates.longitude,
                        locationName = prediction.primaryText,
                        locationSubtitle = prediction.secondaryText.takeIf { it.isNotBlank() }
                    )
                }
                .onFailure { error ->
                    _effect.send(
                        MapPickerEffect.ShowSnackbar(
                            "Failed to select location: ${error.message ?: "Unknown error"}"
                        )
                    )
                }
        }
    }

    fun clearSuggestions() {
        autocompleteJob?.cancel()
        _uiState.update { it.copy(locationSuggestions = emptyList(), isLoadingLocationSuggestions = false) }
    }

    private suspend fun fetchLocationSuggestions(query: String, biasLocation: LatLng?) {
        _uiState.update { it.copy(isLoadingLocationSuggestions = true) }
        getAutocompleteSuggestionsUseCase(
            query = query,
            location = biasLocation,
            radiusMeters = 50000
        ).onSuccess { suggestions ->
            _uiState.update {
                it.copy(
                    locationSuggestions = suggestions,
                    isLoadingLocationSuggestions = false
                )
            }
        }.onFailure {
            _uiState.update { it.copy(locationSuggestions = emptyList(), isLoadingLocationSuggestions = false) }
        }
    }

    private fun emitMoveCameraEffect(
        latitude: Double,
        longitude: Double,
        locationName: String,
        locationSubtitle: String?
    ) {
        viewModelScope.launch {
            _effect.send(
                MapPickerEffect.MoveCameraToLocation(
                    latitude = latitude,
                    longitude = longitude,
                    locationName = locationName,
                    locationSubtitle = locationSubtitle
                )
            )
        }
    }
}
