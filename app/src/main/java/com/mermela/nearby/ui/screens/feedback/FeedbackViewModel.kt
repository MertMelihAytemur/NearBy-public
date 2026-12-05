package com.mermela.nearby.ui.screens.feedback

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.SubmitFeedbackRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FeedbackUiState(
    val message: String = "",
    val isSubmitting: Boolean = false
)

sealed interface FeedbackEffect {
    data object Submitted : FeedbackEffect
    data class ShowError(val message: String) : FeedbackEffect
}

@HiltViewModel
class FeedbackViewModel @Inject constructor(
    private val nearbyApiService: NearbyApiService
) : ViewModel() {

    private val _state = MutableStateFlow(FeedbackUiState())
    val state: StateFlow<FeedbackUiState> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<FeedbackEffect>()
    val effect: SharedFlow<FeedbackEffect> = _effect.asSharedFlow()

    fun updateMessage(message: String) {
        _state.value = _state.value.copy(message = message)
    }

    fun submitFeedback() {
        val message = _state.value.message.trim()
        if (message.isBlank() || _state.value.isSubmitting) return

        viewModelScope.launch {
            _state.value = _state.value.copy(isSubmitting = true)

            runCatching {
                nearbyApiService.submitFeedback(SubmitFeedbackRequest(message = message))
            }.onSuccess { response ->
                if (response.success && response.data != null) {
                    _state.value = FeedbackUiState()
                    _effect.emit(FeedbackEffect.Submitted)
                } else {
                    _state.value = _state.value.copy(isSubmitting = false)
                    _effect.emit(
                        FeedbackEffect.ShowError(
                            response.error?.userFacing ?: "Feedback could not be sent."
                        )
                    )
                }
            }.onFailure { error ->
                _state.value = _state.value.copy(isSubmitting = false)
                _effect.emit(
                    FeedbackEffect.ShowError(
                        error.message ?: "Feedback could not be sent."
                    )
                )
            }
        }
    }
}
