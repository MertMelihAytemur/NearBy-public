package com.mermela.nearby.ui.screens.favorites

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.R
import com.mermela.nearby.data.collections.AssistantCollectionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * State holder for [AssistantFavoritesScreen] — the 3-card Favoriler
 * index. Hits `GET /v2/assistant/collections` once on init and on
 * explicit [refresh]. Failure surfaces as a non-null `error` on the
 * state; the UI shows the cards in a placeholder state plus a small
 * retry affordance (UI side; this VM only exposes the data).
 */
@HiltViewModel
class AssistantFavoritesViewModel @Inject constructor(
    private val repository: AssistantCollectionsRepository,
    private val summaryCache: com.mermela.nearby.data.cache.CollectionsSummaryCache,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(FavoritesUiState())
    val state: StateFlow<FavoritesUiState> = _state.asStateFlow()

    init {
        refresh(silent = false)
    }

    /**
     * Re-loads the 3 collection summaries.
     *
     * [silent] = true means "we already have data on screen, fetch in
     * the background and swap when it lands" — the UI won't drop into
     * a shimmer / blank state. Used by the screen's on-resume
     * LaunchedEffect so revisiting the Favoriler tab feels instant
     * but still picks up newly-saved places from other surfaces.
     *
     * [silent] = false is the cold-load behaviour — we mark
     * `isFirstLoad = true` until the first response lands so the
     * screen can render its shimmer placeholders.
     */
    fun refresh(silent: Boolean = true) {
        _state.update {
            it.copy(
                isLoading = true,
                error = null,
                // Only flip into "first load" shimmer when there is
                // genuinely nothing on screen yet. A silent refresh
                // never triggers it even if summaries are empty;
                // empty-after-load is a real state, not a loading one.
                isFirstLoad = if (silent) it.isFirstLoad else it.summaries.isEmpty(),
            )
        }
        viewModelScope.launch {
            if (!silent && _state.value.summaries.isEmpty()) {
                summaryCache.read()?.takeIf { it.isNotEmpty() }?.let { cached ->
                    _state.update { it.copy(isFirstLoad = false, summaries = cached) }
                    com.mermela.nearby.data.cache.ImagePrefetcher.prefetch(
                        appContext, cached.flatMap { s -> s.thumbnailUrls },
                    )
                }
            }
            repository.loadSummaries()
                .onSuccess { summaries ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isFirstLoad = false,
                            summaries = summaries,
                            error = null,
                        )
                    }
                    summaryCache.write(summaries)
                    com.mermela.nearby.data.cache.ImagePrefetcher.prefetch(
                        appContext, summaries.flatMap { s -> s.thumbnailUrls },
                    )
                }
                .onFailure { t ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isFirstLoad = false,
                            error = t.message ?: appContext.getString(R.string.error_load_generic),
                        )
                    }
                }
        }
    }
}

/**
 * `summaries` is always non-null (empty list means "loaded but no
 * collections"); `isLoading` is the spinner gate. [isFirstLoad] gates
 * the shimmer placeholders specifically — true only on the very first
 * load with no prior data; silent refreshes never set it. When
 * [error] is set the UI replaces the cards with a retry block, but
 * stale `summaries` from a previous successful load is kept so a
 * brief refresh failure doesn't blank the screen.
 */
data class FavoritesUiState(
    val isLoading: Boolean = true,
    val isFirstLoad: Boolean = true,
    val summaries: List<CollectionSummary> = emptyList(),
    val error: String? = null,
)
