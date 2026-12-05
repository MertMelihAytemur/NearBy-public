package com.mermela.nearby.ui.screens.profile

import com.mermela.nearby.domain.model.DistanceUnit
import com.mermela.nearby.domain.model.UserSettings
import com.mermela.nearby.core.base.UiEffect
import com.mermela.nearby.core.base.UiIntent
import com.mermela.nearby.core.base.UiState

data class ProfileUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val isLoggedIn: Boolean = false,
    val isGuest: Boolean = true,
    val userName: String? = null,
    val userEmail: String? = null,
    val userPhotoUrl: String? = null,
    val showLogoutDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val showDeleteFinalDialog: Boolean = false,
    val isDeletingAccount: Boolean = false
) : UiState

sealed interface ProfileIntent : UiIntent {
    data class SetDistanceUnit(val unit: DistanceUnit) : ProfileIntent
    data class SetShowOpenNow(val show: Boolean) : ProfileIntent
    data class SetNotificationsEnabled(val enabled: Boolean) : ProfileIntent
    data class SetHomeRadius(val radiusMeters: Int) : ProfileIntent
    object ShowLogoutDialog : ProfileIntent
    object HideLogoutDialog : ProfileIntent
    object Logout : ProfileIntent
    object ShowDeleteDialog : ProfileIntent
    object HideDeleteDialog : ProfileIntent
    object ShowDeleteFinalDialog : ProfileIntent
    object HideDeleteFinalDialog : ProfileIntent
    object ConfirmDeleteAccount : ProfileIntent
}

sealed interface ProfileEffect : UiEffect {
    object NavigateToLogin : ProfileEffect
    data class ShowSnackbar(val message: String) : ProfileEffect
}
