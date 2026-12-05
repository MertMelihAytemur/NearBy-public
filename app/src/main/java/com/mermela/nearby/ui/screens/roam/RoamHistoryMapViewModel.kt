package com.mermela.nearby.ui.screens.roam

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.local.TokenManager
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class RoamHistoryMapUiState(
    val discoveries: List<RoamDiscoveryDto> = emptyList(),
    val photoUrl: String? = null,
    val isLoading: Boolean = false,
    val isWiping: Boolean = false,
    val errored: Boolean = false,
)

@HiltViewModel
class RoamHistoryMapViewModel @Inject constructor(
    private val repository: RoamRepository,
    private val tokenManager: TokenManager,
) : ViewModel() {

    private val _state = MutableStateFlow(RoamHistoryMapUiState())
    val state: StateFlow<RoamHistoryMapUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val url = tokenManager.userPhotoUrl.first()
            _state.update { it.copy(photoUrl = url) }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errored = false) }
            repository.historyDiscoveries(limit = 1000)
                .onSuccess { items ->
                    _state.update {
                        it.copy(
                            discoveries = items.filter { d -> d.lat != null && d.lng != null },
                            isLoading = false,
                        )
                    }
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.history.map] fetch failed")
                    _state.update { it.copy(isLoading = false, errored = true) }
                }
        }
    }

    fun wipeHistory(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isWiping = true) }
            repository.wipeHistory()
                .onSuccess {
                    _state.update {
                        it.copy(discoveries = emptyList(), isWiping = false)
                    }
                    onDone(true)
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.history.map] wipe failed")
                    _state.update { it.copy(isWiping = false) }
                    onDone(false)
                }
        }
    }
}
