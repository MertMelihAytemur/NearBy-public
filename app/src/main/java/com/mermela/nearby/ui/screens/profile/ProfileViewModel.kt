package com.mermela.nearby.ui.screens.profile

import androidx.lifecycle.viewModelScope
import com.mermela.nearby.core.roam.RoamSessionService
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.domain.repository.SettingsRepository
import com.mermela.nearby.core.base.CoreViewModel
import com.mermela.nearby.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject



/**
 * ViewModel for Profile screen.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    private val apiService: NearbyApiService,
    private val guestWall: com.mermela.nearby.core.auth.GuestWallEvents,
    @ApplicationContext
    private val appContext: android.content.Context,
) : CoreViewModel<ProfileUiState, ProfileIntent, ProfileEffect>(ProfileUiState()) {

    private var emissionCount = 0

    fun requestSignIn() = guestWall.request()

    init {
        combine(
            settingsRepository.getSettings(),
            authRepository.isAuthenticated,
            authRepository.isGuest,
            authRepository.userName,
            authRepository.userEmail,
            authRepository.userPhotoUrl
        ) { values ->
            val settings = values[0] as com.mermela.nearby.domain.model.UserSettings
            val isAuthenticated = values[1] as Boolean
            val isGuest = values[2] as Boolean
            val userName = values[3] as String?
            val userEmail = values[4] as String?
            val userPhotoUrl = values[5] as String?
            ProfileUiState(
                isLoading = false,
                settings = settings,
                isLoggedIn = isAuthenticated,
                isGuest = isGuest,
                userName = userName,
                userEmail = userEmail,
                userPhotoUrl = userPhotoUrl
            )
        }
        .onEach { newState ->
            emissionCount++
            // DataStore emits defaults first, then real values.
            // Skip the first emission if user looks not-logged-in (could be stale defaults).
            // Accept immediately if: user IS logged in, or it's the 2nd+ emission.
            if (emissionCount == 1 && !newState.isLoggedIn && newState.userName.isNullOrEmpty()) {
                return@onEach
            }
            updateState { 
                newState.copy(
                    showLogoutDialog = this.showLogoutDialog,
                    showDeleteDialog = this.showDeleteDialog,
                    showDeleteFinalDialog = this.showDeleteFinalDialog,
                    isDeletingAccount = this.isDeletingAccount
                )
            }
        }
        .launchIn(viewModelScope)

        // Safety: if combine never emits a second time (guest user), stop loading after a short delay
        viewModelScope.launch {
            kotlinx.coroutines.delay(500)
            if (currentState.isLoading) {
                updateState { copy(isLoading = false) }
            }
        }
    }

    override suspend fun handleIntent(intent: ProfileIntent) {
        when (intent) {
            is ProfileIntent.SetDistanceUnit -> {
                settingsRepository.setDistanceUnit(intent.unit)
            }
            is ProfileIntent.SetShowOpenNow -> {
                settingsRepository.setShowOpenNowByDefault(intent.show)
            }
            is ProfileIntent.SetNotificationsEnabled -> {
                settingsRepository.setNotificationsEnabled(intent.enabled)
            }
            is ProfileIntent.SetHomeRadius -> {
                settingsRepository.setHomeRadiusMeters(intent.radiusMeters)
            }
            ProfileIntent.ShowLogoutDialog -> {
                updateState { copy(showLogoutDialog = true) }
            }
            ProfileIntent.HideLogoutDialog -> {
                updateState { copy(showLogoutDialog = false) }
            }
            ProfileIntent.Logout -> {
                updateState { copy(showLogoutDialog = false) }
                // Stop any active Roam Mode session before tearing down auth.
                // Otherwise the foreground service keeps running with no
                // logged-in user → server pings get 401, notification stays
                // until the OS GCs the service. Local stop is sync.
                RoamSessionService.stop(appContext)
                authRepository.logout()
                sendEffect(ProfileEffect.NavigateToLogin)
            }
            ProfileIntent.ShowDeleteDialog -> {
                updateState { copy(showDeleteDialog = true) }
            }
            ProfileIntent.HideDeleteDialog -> {
                updateState { copy(showDeleteDialog = false, showDeleteFinalDialog = false) }
            }
            ProfileIntent.ShowDeleteFinalDialog -> {
                updateState { copy(showDeleteDialog = false, showDeleteFinalDialog = true) }
            }
            ProfileIntent.HideDeleteFinalDialog -> {
                updateState { copy(showDeleteFinalDialog = false) }
            }
            ProfileIntent.ConfirmDeleteAccount -> {
                updateState { copy(isDeletingAccount = true) }
                try {
                    RoamSessionService.stop(appContext)
                    val response = apiService.deleteAccount()
                    if (response.success && response.data?.success == true) {
                        updateState { copy(showDeleteFinalDialog = false, isDeletingAccount = false) }
                        authRepository.logout()
                        sendEffect(ProfileEffect.NavigateToLogin)
                    } else {
                        updateState { copy(isDeletingAccount = false) }
                        sendEffect(ProfileEffect.ShowSnackbar(
                            response.error?.userFacing ?: "Failed to delete account"
                        ))
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to delete account")
                    updateState { copy(isDeletingAccount = false) }
                    sendEffect(ProfileEffect.ShowSnackbar("Failed to delete account. Please try again."))
                }
            }
        }
    }
}
