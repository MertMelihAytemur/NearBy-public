package com.mermela.nearby.ui.screens.onboarding

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun OnboardingScreen(
    onOnboardingComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    NearbyInteractiveOnboarding(
        onNotificationDecision = viewModel::setNotificationsEnabled,
        onProfileCaptured = viewModel::saveProfileDraft,
        onComplete = {
            viewModel.completeOnboarding()
            onOnboardingComplete()
        }
    )
}
