package com.mermela.nearby.data.subscription

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.remote.api.NearbyApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single client-side source for premium + per-feature free-limit state, fed
 * by the server's GET /v1/user/entitlements. The chat input bar, paywall
 * triggers and any "limit reached" UI read from [state]. Refreshed from the
 * central app-resume hook, after every chat turn, and after purchase/restore.
 */
@Singleton
class EntitlementRepository @Inject constructor(
    private val api: NearbyApiService,
    private val crashReporter: CrashReporter,
) {
    data class State(
        val isPremium: Boolean = false,
        val chatReached: Boolean = false,
        val placeGuideReached: Boolean = false,
        val tripReached: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    suspend fun refresh() {
        try {
            val data = api.getEntitlements().data ?: return
            _state.value = State(
                isPremium = data.isPremium,
                chatReached = data.limits["chat"]?.reached == true,
                placeGuideReached = data.limits["place_guide"]?.reached == true,
                tripReached = data.limits["trip"]?.reached == true,
            )
        } catch (e: Exception) {
            crashReporter.recordHandledException(e, "EntitlementRepository.refresh")
        }
    }
}
