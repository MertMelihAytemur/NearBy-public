package com.mermela.nearby.ui.screens.roam

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.core.notifications.AssistantNotificationStore
import com.mermela.nearby.data.roam.ROAM_CONSENT_VERSION
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject

data class RoamModeUiState(
    val activeSession: RoamSessionDto? = null,
    val isLoading: Boolean = false,
    val isStarting: Boolean = false,
    val isStopping: Boolean = false,
    val isCheckingConsent: Boolean = false,
    val isGrantingConsent: Boolean = false,
    val isWithdrawingConsent: Boolean = false,
    val isWipingHistory: Boolean = false,
    val isWipingAssistantHistory: Boolean = false,
    val consentActive: Boolean? = null,
    val errorKey: String? = null,
)

@HiltViewModel
class RoamModeViewModel @Inject constructor(
    private val repository: RoamRepository,
    private val api: com.mermela.nearby.data.remote.api.NearbyApiService,
    private val notificationStore: AssistantNotificationStore,
    private val guestWall: com.mermela.nearby.core.auth.GuestWallEvents,
) : ViewModel() {

    private val _state = MutableStateFlow(RoamModeUiState())
    val state: StateFlow<RoamModeUiState> = _state.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            notificationStore.roamStateChangedEvents.collect {
                refresh()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorKey = null) }
            repository.activeSession()
                .onSuccess { session ->
                    _state.update { it.copy(activeSession = session, isLoading = false) }
                }
                .onFailure { t ->
                    Timber.w(t, "[gezi] activeSession fetch failed")
                    _state.update { it.copy(isLoading = false) }
                }
        }
    }

    fun start(
        categories: List<String>,
        radiusM: Int,
        durationMin: Int,
        notifyEnabled: Boolean,
        notifyIntervalMin: Int,
        onDone: (RoamSessionDto?) -> Unit,
    ) {
        if (guestWall.isGuest()) {
            guestWall.request(com.mermela.nearby.core.auth.GuestWallAction.START_ROAM)
            onDone(null)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isStarting = true, errorKey = null) }
            repository.start(categories, radiusM, durationMin, notifyEnabled, notifyIntervalMin)
                .onSuccess { session ->
                    _state.update { it.copy(activeSession = session, isStarting = false) }
                    // Pass the session DIRECTLY to the callback. Reading
                    // state.activeSession from a Compose `collectAsState`
                    // in the call-site lambda raced against the snapshot
                    // system and sometimes saw null, which silently
                    // skipped RoamSessionService.start (= no foreground
                    // notif, no pings, no discoveries).
                    onDone(session)
                }
                .onFailure { t ->
                    Timber.w(t, "[gezi] start failed")
                    _state.update { it.copy(isStarting = false, errorKey = "gezi_sheet_start_error") }
                    onDone(null)
                }
        }
    }

    fun stop(onDone: (Boolean) -> Unit = {}) {
        val sessionId = _state.value.activeSession?.id ?: return
        viewModelScope.launch {
            _state.update { it.copy(isStopping = true) }
            repository.stop(sessionId)
                .onSuccess {
                    _state.update { it.copy(activeSession = null, isStopping = false) }
                    onDone(true)
                }
                .onFailure { t ->
                    Timber.w(t, "[gezi] stop failed")
                    _state.update { it.copy(isStopping = false) }
                    onDone(false)
                }
        }
    }

    fun checkConsent(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isCheckingConsent = true) }
            repository.getConsent()
                .onSuccess { dto ->
                    val active = dto?.active == true && dto.version == ROAM_CONSENT_VERSION
                    _state.update { it.copy(consentActive = active, isCheckingConsent = false) }
                    onDone(active)
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.consent] fetch failed")
                    _state.update { it.copy(isCheckingConsent = false) }
                    onDone(false)
                }
        }
    }

    fun grantConsent(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isGrantingConsent = true) }
            repository.grantConsent()
                .onSuccess {
                    _state.update { it.copy(consentActive = true, isGrantingConsent = false) }
                    onDone(true)
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.consent] grant failed")
                    _state.update { it.copy(isGrantingConsent = false) }
                    onDone(false)
                }
        }
    }

    fun withdrawConsent(onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isWithdrawingConsent = true) }
            repository.withdrawConsent()
                .onSuccess {
                    _state.update {
                        it.copy(
                            consentActive = false,
                            activeSession = null,
                            isWithdrawingConsent = false,
                        )
                    }
                    onDone(true)
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.consent] withdraw failed")
                    _state.update { it.copy(isWithdrawingConsent = false) }
                    onDone(false)
                }
        }
    }

    fun wipeHistory(onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isWipingHistory = true) }
            repository.wipeHistory()
                .onSuccess {
                    _state.update { it.copy(activeSession = null, isWipingHistory = false) }
                    onDone(true)
                }
                .onFailure { t ->
                    Timber.w(t, "[roam.data] wipe failed")
                    _state.update { it.copy(isWipingHistory = false) }
                    onDone(false)
                }
        }
    }

    fun wipeAssistantHistory(onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isWipingAssistantHistory = true) }
            runCatching { api.assistantWipeHistory() }
                .onSuccess {
                    _state.update { it.copy(isWipingAssistantHistory = false) }
                    onDone(true)
                }
                .onFailure { t ->
                    Timber.w(t, "[assistant.history] wipe failed")
                    _state.update { it.copy(isWipingAssistantHistory = false) }
                    onDone(false)
                }
        }
    }
}

internal fun minutesLeft(endsAtIso: String): Int {
    return runCatching {
        val ends = Instant.parse(endsAtIso)
        val now = Instant.now()
        java.time.Duration.between(now, ends).toMinutes().toInt().coerceAtLeast(0)
    }.getOrDefault(0)
}
