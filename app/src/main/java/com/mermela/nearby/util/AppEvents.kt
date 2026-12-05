package com.mermela.nearby.util

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Singleton object to handle app-wide UI events.
 */
object AppEvents {
    /** Tracks whether the paywall has been shown this app lifecycle (process). */
    @Volatile
    var paywallShownThisSession: Boolean = false

    private val _homeEvents = MutableSharedFlow<HomeUiEvent>(extraBufferCapacity = 1)
    val homeEvents = _homeEvents.asSharedFlow()

    suspend fun emitHomeEvent(event: HomeUiEvent) {
        _homeEvents.emit(event)
    }

    fun tryEmitHomeEvent(event: HomeUiEvent) {
        _homeEvents.tryEmit(event)
    }
}

sealed interface HomeUiEvent {
    data object ResetAndScrollToTop : HomeUiEvent
}
