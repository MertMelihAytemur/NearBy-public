package com.mermela.nearby.ui.screens.recommendations

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.recommendation.RecommendationRepository
import com.mermela.nearby.data.remote.dto.nearby.RecommendationDto
import com.mermela.nearby.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.navigation.toRoute
import timber.log.Timber
import javax.inject.Inject

data class RecommendationDetailUiState(
    val rec: RecommendationDto? = null,
    val isLoading: Boolean = false,
    val errorKey: String? = null,
)

@HiltViewModel
class RecommendationDetailViewModel @Inject constructor(
    private val repository: RecommendationRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val recommendationId: String =
        savedStateHandle.toRoute<Route.RecommendationDetail>().recommendationId

    private val _state = MutableStateFlow(RecommendationDetailUiState())
    val state: StateFlow<RecommendationDetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorKey = null) }
            repository.get(recommendationId)
                .onSuccess { rec ->
                    _state.update { it.copy(rec = rec, isLoading = false) }
                    if (rec.status in setOf("pending", "delivered")) {
                        repository.markRead(rec.id)
                    }
                }
                .onFailure { t ->
                    Timber.w(t, "[rec-detail] load failed id=$recommendationId")
                    _state.update { it.copy(isLoading = false, errorKey = "rec_detail_error_fetch") }
                }
        }
    }

    fun markClicked() {
        viewModelScope.launch {
            repository.markClicked(recommendationId)
        }
    }
}
