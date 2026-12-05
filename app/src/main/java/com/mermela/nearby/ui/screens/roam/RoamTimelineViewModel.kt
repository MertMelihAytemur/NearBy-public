package com.mermela.nearby.ui.screens.roam

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.remote.dto.nearby.RoamTimelineResponse
import com.mermela.nearby.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class RoamTimelineUiState(
    val response: RoamTimelineResponse? = null,
    val isLoading: Boolean = false,
    val errorKey: String? = null,
)

@HiltViewModel
class RoamTimelineViewModel @Inject constructor(
    private val repository: RoamRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val sessionId: String = savedStateHandle.toRoute<Route.RoamTimeline>().sessionId

    private val _state = MutableStateFlow(RoamTimelineUiState())
    val state: StateFlow<RoamTimelineUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorKey = null) }
            repository.timeline(sessionId)
                .onSuccess { resp ->
                    _state.update { it.copy(response = resp, isLoading = false) }
                }
                .onFailure { t ->
                    Timber.w(t, "[gezi-timeline] load failed sid=$sessionId")
                    _state.update { it.copy(isLoading = false, errorKey = "rec_detail_error_fetch") }
                }
        }
    }
}
