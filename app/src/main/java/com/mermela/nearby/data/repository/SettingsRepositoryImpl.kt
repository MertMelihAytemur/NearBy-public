package com.mermela.nearby.data.repository

import com.mermela.nearby.data.datastore.PreferencesManager
import com.mermela.nearby.domain.model.DistanceUnit
import com.mermela.nearby.domain.model.UserSettings
import com.mermela.nearby.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of SettingsRepository using DataStore.
 */
@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val preferencesManager: PreferencesManager
) : SettingsRepository {
    
    override fun getSettings(): Flow<UserSettings> {
        return preferencesManager.settings
    }
    
    override fun hasCompletedOnboarding(): Flow<Boolean> {
        return preferencesManager.hasCompletedOnboarding
    }
    
    override suspend fun setOnboardingCompleted(completed: Boolean) {
        preferencesManager.setOnboardingCompleted(completed)
    }
    
    override suspend fun setDistanceUnit(unit: DistanceUnit) {
        preferencesManager.setDistanceUnit(unit)
    }
    
    override suspend fun setLastSearchQuery(query: String) {
        preferencesManager.setLastSearchQuery(query)
    }
    
    override suspend fun setDefaultSearchRadius(radiusMeters: Int) {
        preferencesManager.setDefaultSearchRadius(radiusMeters)
    }
    
    override suspend fun setMapZoomLevel(zoomLevel: Float) {
        preferencesManager.setMapZoomLevel(zoomLevel)
    }
    
    override suspend fun setShowOpenNowByDefault(show: Boolean) {
        preferencesManager.setShowOpenNowByDefault(show)
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        preferencesManager.setNotificationsEnabled(enabled)
    }

    override suspend fun setDarkModeEnabled(enabled: Boolean) {
        preferencesManager.setDarkModeEnabled(enabled)
    }

    override suspend fun setHomeRadiusMeters(radiusMeters: Int) {
        preferencesManager.setHomeRadiusMeters(radiusMeters)
    }

    override suspend fun setSelectedLocation(type: String, latitude: Double, longitude: Double, name: String) {
        preferencesManager.setSelectedLocation(type, latitude, longitude, name)
    }

    override suspend fun clearSelectedLocation() {
        preferencesManager.clearSelectedLocation()
    }

    override fun getSelectedLocation(): Flow<PreferencesManager.PersistedLocation?> {
        return preferencesManager.selectedLocation
    }
}
