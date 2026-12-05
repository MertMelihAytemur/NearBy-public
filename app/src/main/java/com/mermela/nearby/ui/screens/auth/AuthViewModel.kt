package com.mermela.nearby.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.core.analytics.AnalyticsEvent
import com.mermela.nearby.core.analytics.AnalyticsEvents
import com.mermela.nearby.core.analytics.AnalyticsManager
import com.mermela.nearby.core.analytics.AnalyticsParams
import com.mermela.nearby.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val analyticsManager: AnalyticsManager
) : ViewModel() {

    sealed class AuthEvent {
        data object Loading : AuthEvent()
        data object Success : AuthEvent()
        data class Error(val message: String?) : AuthEvent()
    }

    private val _authEvent = MutableSharedFlow<AuthEvent>()
    val authEvent = _authEvent.asSharedFlow()

    fun continueAsGuest() {
        viewModelScope.launch {
            analyticsManager.logEvent(
                AnalyticsEvent(
                    name = AnalyticsEvents.LOGIN_STARTED,
                    parameters = mapOf(AnalyticsParams.SOURCE to "guest")
                )
            )
            _authEvent.emit(AuthEvent.Loading)
            authRepository.createGuestSession()
                .onSuccess {
                    analyticsManager.logEvent(
                        AnalyticsEvent(
                            name = AnalyticsEvents.LOGIN_SUCCEEDED,
                            parameters = mapOf(AnalyticsParams.SOURCE to "guest"),
                            sendToServer = true
                        )
                    )
                    _authEvent.emit(AuthEvent.Success)
                }
                .onFailure {
                    analyticsManager.logEvent(
                        AnalyticsEvent(
                            name = AnalyticsEvents.LOGIN_FAILED,
                            parameters = mapOf(
                                AnalyticsParams.SOURCE to "guest",
                                AnalyticsParams.ERROR_TYPE to it::class.java.simpleName
                            )
                        )
                    )
                    _authEvent.emit(AuthEvent.Error(it.message))
                }
        }
    }

    fun signInWithGoogle(idToken: String, name: String?, email: String?, photoUrl: String? = null) {
        viewModelScope.launch {
            analyticsManager.logEvent(
                AnalyticsEvent(
                    name = AnalyticsEvents.LOGIN_STARTED,
                    parameters = mapOf(AnalyticsParams.SOURCE to "google")
                )
            )
            _authEvent.emit(AuthEvent.Loading)
            authRepository.loginGoogle(idToken, name, email, photoUrl)
                .onSuccess {
                    analyticsManager.setUserProperty(AnalyticsParams.AUTH_STATE, "signed_in")
                    analyticsManager.logEvent(
                        AnalyticsEvent(
                            name = AnalyticsEvents.LOGIN_SUCCEEDED,
                            parameters = mapOf(AnalyticsParams.SOURCE to "google"),
                            sendToServer = true
                        )
                    )
                    _authEvent.emit(AuthEvent.Success)
                }
                .onFailure {
                    analyticsManager.logEvent(
                        AnalyticsEvent(
                            name = AnalyticsEvents.LOGIN_FAILED,
                            parameters = mapOf(
                                AnalyticsParams.SOURCE to "google",
                                AnalyticsParams.ERROR_TYPE to it::class.java.simpleName
                            )
                        )
                    )
                    _authEvent.emit(AuthEvent.Error(it.message))
                }
        }
    }
}
