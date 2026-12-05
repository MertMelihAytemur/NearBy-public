package com.mermela.nearby.ui.screens.favorites

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mermela.nearby.R
import com.mermela.nearby.data.collections.AssistantCollectionsRepository
import com.mermela.nearby.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * State holder for [AssistantPlaceListScreen] — the per-collection list
 * screen reached by tapping any of the three Favoriler index cards.
 *
 * Pulls the [CollectionType] from the route args (`Route.AssistantPlaceList.
 * collectionType` wire string) and loads page 1 on init. Pagination
 * (cursor = `nextOffset`) lands when scroll reaches the bottom — handled
 * via [loadNextPage]; UI just emits the trigger.
 */
@HiltViewModel
class AssistantPlaceListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AssistantCollectionsRepository,
    private val detailPrefetcher: com.mermela.nearby.data.cache.PlaceDetailPrefetcher,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val args = savedStateHandle.toRoute<Route.AssistantPlaceList>()
    val type: CollectionType = runCatching { CollectionType.valueOf(args.collectionType) }
        .getOrDefault(CollectionType.SAVED)
    val title: String = args.title

    private val _state = MutableStateFlow(PlaceListUiState())
    val state: StateFlow<PlaceListUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh(silent: Boolean = false) {
        if (!silent) _state.update { PlaceListUiState(isLoading = true) }
        viewModelScope.launch {
            repository.loadList(type = type, limit = PAGE_SIZE, offset = 0)
                .onSuccess { page ->
                    _state.update {
                        PlaceListUiState(
                            isLoading = false,
                            items = page.items,
                            nextOffset = page.nextOffset,
                            error = null,
                        )
                    }
                    detailPrefetcher.prefetch(page.items.map { it.placeId })
                }
                .onFailure { t ->
                    if (!silent) {
                        _state.update { it.copy(isLoading = false, error = t.message ?: appContext.getString(R.string.error_load_generic)) }
                    }
                }
        }
    }

    /**
     * Optimistically removes a place from the current list and fires
     * DELETE /v2/assistant/collections/{type}/{placeId}. On failure
     * the row snaps back so the user isn't left with phantom-deleted
     * state.
     */
    fun removeItem(placeId: String) {
        val before = _state.value.items
        _state.update { it.copy(items = before.filterNot { p -> p.placeId == placeId }) }
        viewModelScope.launch {
            repository.remove(type = type, placeId = placeId)
                .onFailure {
                    _state.update { it.copy(items = before) }
                }
        }
    }

    fun setEditMode(enabled: Boolean) {
        _state.update {
            if (enabled) it.copy(isEditMode = true)
            else it.copy(isEditMode = false, selectedIds = emptySet())
        }
    }

    fun toggleSelection(placeId: String) {
        _state.update {
            val next = if (placeId in it.selectedIds) it.selectedIds - placeId
            else it.selectedIds + placeId
            it.copy(selectedIds = next)
        }
    }

    fun toggleSelectAll() {
        _state.update {
            val allIds = it.items.map { p -> p.placeId }.toSet()
            val next = if (it.selectedIds.size == allIds.size && it.selectedIds.isNotEmpty()) {
                emptySet()
            } else {
                allIds
            }
            it.copy(selectedIds = next)
        }
    }

    fun deleteSelected() {
        val ids = _state.value.selectedIds
        if (ids.isEmpty()) return
        val before = _state.value.items
        _state.update {
            it.copy(
                items = before.filterNot { p -> p.placeId in ids },
                selectedIds = emptySet(),
                isEditMode = false,
            )
        }
        viewModelScope.launch {
            ids.forEach { placeId ->
                repository.remove(type = type, placeId = placeId)
                    .onFailure {
                        _state.update { st -> st.copy(items = before) }
                        return@launch
                    }
            }
        }
    }

    fun loadNextPage() {
        val current = _state.value
        val next = current.nextOffset ?: return
        if (current.isPaging) return
        _state.update { it.copy(isPaging = true) }
        viewModelScope.launch {
            repository.loadList(type = type, limit = PAGE_SIZE, offset = next)
                .onSuccess { page ->
                    _state.update {
                        it.copy(
                            isPaging = false,
                            items = it.items + page.items,
                            nextOffset = page.nextOffset,
                        )
                    }
                    detailPrefetcher.prefetch(page.items.map { it.placeId })
                }
                .onFailure {
                    _state.update { it.copy(isPaging = false) }
                }
        }
    }

    private companion object {
        const val PAGE_SIZE = 50
    }
}

data class PlaceListUiState(
    val isLoading: Boolean = true,
    val isPaging: Boolean = false,
    val items: List<CollectionPlace> = emptyList(),
    val nextOffset: Int? = null,
    val error: String? = null,
    val isEditMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
)
