package com.mermela.nearby.core.auth

import com.mermela.nearby.domain.repository.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Which guarded action triggered the sign-in wall — drives the sheet's copy. */
enum class GuestWallAction { SAVE_PLACE, SAVE_TRIP, CONVERT_DISCOVERY, START_ROAM, GENERIC }

/**
 * Soft-wall for guest users. Holds a synchronous [isGuest] snapshot (so any
 * action site can guard in one line without its own auth wiring) and a
 * one-shot [requested] signal the nav graph observes to show the sign-in
 * wall when a guest tries a persistent action (save a place, keep a trip,
 * start roam).
 */
@Singleton
class GuestWallEvents @Inject constructor(
    authRepository: AuthRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var guest: Boolean = false

    init {
        scope.launch { authRepository.isGuest.collect { guest = it } }
    }

    private val _requested = MutableSharedFlow<GuestWallAction>(extraBufferCapacity = 1)
    val requested: SharedFlow<GuestWallAction> = _requested.asSharedFlow()

    /** True when the current session is a guest (no account). */
    fun isGuest(): Boolean = guest

    fun request(action: GuestWallAction = GuestWallAction.GENERIC) {
        _requested.tryEmit(action)
    }
}
