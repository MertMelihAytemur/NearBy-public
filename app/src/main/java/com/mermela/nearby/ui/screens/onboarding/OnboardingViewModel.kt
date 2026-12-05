package com.mermela.nearby.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.data.datastore.PreferencesManager
import com.mermela.nearby.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Onboarding screen.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val preferencesManager: PreferencesManager,
) : ViewModel() {

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
        }
    }

    fun saveProfileDraft(themes: Set<String>, diet: String?, budget: String?, party: String?) {
        viewModelScope.launch {
            preferencesManager.saveOnboardingProfileDraft(themes, diet, budget, party)
        }
    }
}
