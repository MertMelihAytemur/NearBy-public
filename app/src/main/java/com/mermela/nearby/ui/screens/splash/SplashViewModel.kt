package com.mermela.nearby.ui.screens.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.AssistantLocationCache
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel for Splash screen to check onboarding status and call landing endpoint.
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    authRepository: com.mermela.nearby.domain.repository.AuthRepository,
    settingsRepository: SettingsRepository,
    private val apiService: NearbyApiService,
    private val locationCache: AssistantLocationCache,
    private val locationRepository: com.mermela.nearby.domain.repository.LocationRepository,
) : ViewModel() {

    /** Cached last location — the globe splash flies to this (same source
     *  the assistant seeds from, so the hand-off is seamless). Null on a
     *  cold first launch. */
    val lastLocation by lazy { runCatching { locationCache.read() }.getOrNull() }

    private val _resolvedLocation =
        MutableStateFlow<com.mermela.nearby.domain.model.LatLng?>(lastLocation)
    val resolvedLocation: StateFlow<com.mermela.nearby.domain.model.LatLng?> =
        _resolvedLocation.asStateFlow()

    fun resolveLocation() {
        viewModelScope.launch {
            // Cap location resolution at 5s — a HIGH_ACCURACY fix can otherwise
            // hang ~30s. On timeout we keep the cached last location (the
            // resolved value already defaults to it; the splash seed falls back
            // to Istanbul when there is none).
            val fresh = withTimeoutOrNull(5_000) {
                locationRepository.getCurrentLocation().getOrNull()
            }
            if (fresh != null) {
                _resolvedLocation.value = fresh
                locationCache.write(fresh)
            }
        }
    }

    val isUserLoggedIn: StateFlow<Boolean?> = authRepository
        .isAuthenticated
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val hasSession: StateFlow<Boolean?> = authRepository
        .hasSession
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val hasCompletedOnboarding: StateFlow<Boolean?> = settingsRepository
        .hasCompletedOnboarding()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _landingChecked = MutableStateFlow(false)
    val landingChecked: StateFlow<Boolean> = _landingChecked.asStateFlow()

    /**
     * Call the landing endpoint. The AppDialogInterceptor will automatically
     * pick up any dialog from the response and forward it to AppDialogManager.
     * We just need to know when the call is done.
     */
    fun checkLanding() {
        viewModelScope.launch {
            try {
                apiService.getLanding()
                Timber.d("Landing check completed successfully")
            } catch (e: Exception) {
                Timber.w(e, "Landing check failed, continuing anyway")
            } finally {
                _landingChecked.value = true
            }
        }
    }
}
