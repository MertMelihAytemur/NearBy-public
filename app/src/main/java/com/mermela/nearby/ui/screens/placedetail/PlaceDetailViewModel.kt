package com.mermela.nearby.ui.screens.placedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.PlaceAnalysisDto
import com.mermela.nearby.data.PlaceDetailEvent
import com.mermela.nearby.data.PlaceDetailRepository
import com.mermela.nearby.data.PlaceSourceDto
import com.mermela.nearby.domain.model.Place
import com.mermela.nearby.domain.usecase.GetPlaceDetailsUseCase
import com.mermela.nearby.domain.usecase.GetSavedPlacesUseCase
import com.mermela.nearby.domain.usecase.SaveToggleResult
import com.mermela.nearby.domain.usecase.ToggleSavePlaceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaceDetailViewModel @Inject constructor(
    private val getPlaceDetailsUseCase: GetPlaceDetailsUseCase,
    private val getSavedPlacesUseCase: GetSavedPlacesUseCase,
    private val toggleSavePlaceUseCase: ToggleSavePlaceUseCase,
    private val detailRepo: PlaceDetailRepository,
    private val guestWall: com.mermela.nearby.core.auth.GuestWallEvents,
) : ViewModel() {

    data class UiState(
        val placeId: String? = null,
        val loading: Boolean = true,
        val place: Place? = null,
        val isSaved: Boolean = false,
        val narrative: String = "",
        val analysis: PlaceAnalysisDto? = null,
        val sources: List<PlaceSourceDto> = emptyList(),
        val analysisLoading: Boolean = true,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var structureJob: Job? = null
    private var streamJob: Job? = null

    fun load(placeId: String) {
        if (_state.value.placeId == placeId && _state.value.place != null) return
        structureJob?.cancel()
        streamJob?.cancel()
        _state.value = UiState(placeId = placeId, loading = true)

        structureJob = viewModelScope.launch {
            val savedIds = getSavedPlacesUseCase().first().map { it.placeId }.toSet()
            getPlaceDetailsUseCase(placeId)
                .onSuccess { place ->
                    _state.update { it.copy(loading = false, place = place, isSaved = placeId in savedIds) }
                }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.message) } }
        }

        streamJob = viewModelScope.launch {
            detailRepo.stream(placeId).collect { ev ->
                when (ev) {
                    is PlaceDetailEvent.Bundle -> _state.update { it.copy(sources = ev.bundle.sources) }
                    is PlaceDetailEvent.NarrativeDelta -> _state.update { it.copy(narrative = it.narrative + ev.text) }
                    is PlaceDetailEvent.Analysis -> _state.update { it.copy(analysis = ev.analysis, analysisLoading = false) }
                    is PlaceDetailEvent.Done -> _state.update { it.copy(analysisLoading = false) }
                    is PlaceDetailEvent.Error -> _state.update { it.copy(analysisLoading = false) }
                }
            }
        }
    }

    fun toggleSave() {
        val place = _state.value.place ?: return
        if (guestWall.isGuest()) {
            guestWall.request(com.mermela.nearby.core.auth.GuestWallAction.SAVE_PLACE)
            return
        }
        viewModelScope.launch {
            when (val result = toggleSavePlaceUseCase(place)) {
                is SaveToggleResult.Success -> _state.update { it.copy(isSaved = result.isSaved) }
                is SaveToggleResult.LimitReached -> Unit
            }
        }
    }
}
