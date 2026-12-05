package com.mermela.nearby.core.onboarding

import com.mermela.nearby.data.datastore.PreferencesManager
import com.mermela.nearby.data.profile.AssistantProfileApi
import com.mermela.nearby.data.profile.ProfilePatchDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OnboardingProfileSync @Inject constructor(
    private val api: AssistantProfileApi,
    private val preferencesManager: PreferencesManager,
) {
    suspend fun flushIfPending() {
        val draft = preferencesManager.readPendingOnboardingProfile() ?: return
        if (draft.themes.isEmpty() && draft.diet == null &&
            draft.budget == null && draft.party == null
        ) {
            preferencesManager.clearPendingOnboardingProfile()
            return
        }
        runCatching {
            api.updateProfile(
                ProfilePatchDto(
                    savedThemes = draft.themes.ifEmpty { null },
                    diet = draft.diet,
                    budgetTier = draft.budget,
                    partyDefault = draft.party,
                )
            )
        }.onSuccess { preferencesManager.clearPendingOnboardingProfile() }
    }
}
