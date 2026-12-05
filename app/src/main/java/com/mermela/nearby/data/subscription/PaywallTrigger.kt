package com.mermela.nearby.data.subscription

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App-wide signal to open the paywall from anywhere. Fed by the network layer
 * when the server returns 403 PREMIUM_REQUIRED or 429 USAGE_LIMIT_EXCEEDED, and
 * collected by [MainAppSwitcher] (which owns the NavController) to navigate to
 * the paywall. Mirrors the AppDialogManager / GlobalDialogHost pattern.
 *
 * Emits a [Reason] so the paywall (later) can tailor copy to why it opened.
 */
@Singleton
class PaywallTrigger @Inject constructor() {

    enum class Reason { PREMIUM_REQUIRED, USAGE_LIMIT_EXCEEDED, MANUAL }

    private val _events = MutableSharedFlow<Reason>(extraBufferCapacity = 1)
    val events: SharedFlow<Reason> = _events.asSharedFlow()

    fun trigger(reason: Reason = Reason.MANUAL) {
        _events.tryEmit(reason)
    }
}
