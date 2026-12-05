package com.mermela.nearby.domain.repository

import com.mermela.nearby.data.datastore.PreferencesManager
import com.mermela.nearby.domain.model.DistanceUnit
import com.mermela.nearby.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for user settings/preferences.
 */
interface SettingsRepository {
    
    /**
     * Get user settings as a Flow.
     */
    fun getSettings(): Flow<UserSettings>
    
    /**
     * Check if onboarding is completed.
     */
    fun hasCompletedOnboarding(): Flow<Boolean>
    
    /**
     * Mark onboarding as completed.
     */
    suspend fun setOnboardingCompleted(completed: Boolean)
    
    /**
     * Update distance unit preference.
     */
    suspend fun setDistanceUnit(unit: DistanceUnit)
    
    /**
     * Save last search query.
     */
    suspend fun setLastSearchQuery(query: String)
    
    /**
     * Update default search radius.
     */
    suspend fun setDefaultSearchRadius(radiusMeters: Int)
    
    /**
     * Update map zoom level.
     */
    suspend fun setMapZoomLevel(zoomLevel: Float)
    
    /**
     * Update show open now default filter.
     */
    suspend fun setShowOpenNowByDefault(show: Boolean)
    
    /**
     * Update notifications preference.
     */
    suspend fun setNotificationsEnabled(enabled: Boolean)
    
    /**
     * Update dark mode preference.
     */
    suspend fun setDarkModeEnabled(enabled: Boolean)

    /**
     * Update home screen search radius in meters.
     */
    suspend fun setHomeRadiusMeters(radiusMeters: Int)

    /**
     * Persist user-selected location to DataStore.
     */
    suspend fun setSelectedLocation(type: String, latitude: Double, longitude: Double, name: String)

    /**
     * Clear persisted selected location (revert to GPS/default).
     */
    suspend fun clearSelectedLocation()

    /**
     * Get persisted selected location as a Flow.
     */
    fun getSelectedLocation(): Flow<PreferencesManager.PersistedLocation?>
}
