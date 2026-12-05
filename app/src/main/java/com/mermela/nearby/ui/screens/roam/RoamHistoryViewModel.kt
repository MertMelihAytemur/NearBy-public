package com.mermela.nearby.ui.screens.roam

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.roam.RoamRouteLocalRepository
import com.mermela.nearby.data.roam.RoamSessionNameStore
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class RoamHistoryUiState(
    val sessions: List<RoamSessionDto> = emptyList(),
    val names: Map<String, String> = emptyMap(),
    val isLoading: Boolean = false,
)

@HiltViewModel
class RoamHistoryViewModel @Inject constructor(
    private val repository: RoamRepository,
    private val routeStore: RoamRouteLocalRepository,
    private val nameStore: RoamSessionNameStore,
) : ViewModel() {

    private val _state = MutableStateFlow(RoamHistoryUiState())
    val state: StateFlow<RoamHistoryUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, names = nameStore.getAll()) }
            repository.listSessions(limit = 50)
                .onSuccess { items ->
                    _state.update { it.copy(sessions = items, isLoading = false) }
                }
                .onFailure { t ->
                    Timber.w(t, "[gezi-history] list failed")
                    _state.update { it.copy(isLoading = false) }
                }
        }
    }

    fun rename(sessionId: String, name: String) {
        nameStore.setName(sessionId, name)
        _state.update { it.copy(names = nameStore.getAll()) }
    }

    fun deleteSession(sessionId: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
                .onSuccess {
                    runCatching { routeStore.deleteRoute(sessionId) }
                    nameStore.remove(sessionId)
                    _state.update {
                        it.copy(
                            sessions = it.sessions.filterNot { s -> s.id == sessionId },
                            names = nameStore.getAll(),
                        )
                    }
                    onDone(true)
                }
                .onFailure { t ->
                    Timber.w(t, "[gezi-history] delete failed")
                    onDone(false)
                }
        }
    }
}
