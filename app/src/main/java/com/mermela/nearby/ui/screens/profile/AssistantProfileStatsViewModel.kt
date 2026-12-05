package com.mermela.nearby.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.profile.AssistantProfileApi
import com.mermela.nearby.data.profile.ProfileStatsDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Small Hilt VM that owns the live profile-stats fetch for
 * [AssistantProfileScreen]. Separated from the v1 [ProfileViewModel]
 * (kept untouched per the "v1 dokunulmaz" rule) so the assistant
 * stats can iterate without disturbing legacy account/settings flows.
 *
 * Fetches on init and on [refresh] calls; surfaces the latest dto
 * via [stats]. Failures degrade silently to the previous value —
 * the profile card already has fallback zeros in its layout, so a
 * broken request shouldn't blank out the rest of the surface.
 */
@HiltViewModel
class AssistantProfileStatsViewModel @Inject constructor(
    private val api: AssistantProfileApi,
) : ViewModel() {

    private val _stats = MutableStateFlow<ProfileStatsDto?>(null)
    val stats: StateFlow<ProfileStatsDto?> = _stats.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching { api.getStats() }
                .onSuccess { _stats.value = it }
                .onFailure { t ->
                    Timber.w(t, "[assistant-profile-stats] fetch failed")
                }
        }
    }
}
