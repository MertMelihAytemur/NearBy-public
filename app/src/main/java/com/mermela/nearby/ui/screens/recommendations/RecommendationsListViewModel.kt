package com.mermela.nearby.ui.screens.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.recommendation.RecommendationRepository
import com.mermela.nearby.data.remote.dto.nearby.RecommendationDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class RecommendationsListUiState(
    val items: List<RecommendationDto> = emptyList(),
    val unreadCount: Int = 0,
    val isLoading: Boolean = false,
    val errorKey: String? = null,
)

@HiltViewModel
class RecommendationsListViewModel @Inject constructor(
    private val repository: RecommendationRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(RecommendationsListUiState())
    val state: StateFlow<RecommendationsListUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorKey = null) }
            repository.list(unreadOnly = false, limit = 50)
                .onSuccess { page ->
                    _state.update {
                        it.copy(
                            items = page.items,
                            unreadCount = page.unreadCount,
                            isLoading = false,
                        )
                    }
                }
                .onFailure { t ->
                    Timber.w(t, "[rec-list] fetch failed")
                    _state.update { it.copy(isLoading = false, errorKey = "rec_list_error_fetch") }
                }
        }
    }

    fun markRead(id: String) {
        viewModelScope.launch {
            repository.markRead(id).onSuccess {
                _state.update { current ->
                    val updated = current.items.map { rec ->
                        if (rec.id == id && rec.status in setOf("pending", "delivered")) {
                            rec.copy(status = "read")
                        } else rec
                    }
                    val unread = updated.count { it.status in setOf("pending", "delivered") }
                    current.copy(items = updated, unreadCount = unread)
                }
            }
        }
    }
}
