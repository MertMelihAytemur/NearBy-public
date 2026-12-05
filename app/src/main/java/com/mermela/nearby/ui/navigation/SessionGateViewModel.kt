package com.mermela.nearby.ui.navigation

import androidx.lifecycle.ViewModel
import com.mermela.nearby.core.auth.GuestWallAction
import com.mermela.nearby.core.auth.GuestWallEvents
import com.mermela.nearby.core.auth.SessionEvents
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject

@HiltViewModel
class SessionGateViewModel @Inject constructor(
    sessionEvents: SessionEvents,
    guestWallEvents: GuestWallEvents,
) : ViewModel() {
    val expired: SharedFlow<Unit> = sessionEvents.expired
    val guestWallRequested: SharedFlow<GuestWallAction> = guestWallEvents.requested
}
