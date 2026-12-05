package com.mermela.nearby.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mermela.nearby.domain.model.DistanceUnit
import com.mermela.nearby.domain.model.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nearby_preferences")

/**
 * Manager for DataStore preferences.
 */
@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore
    
    companion object {
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        private val KEY_LAST_SEARCH_QUERY = stringPreferencesKey("last_search_query")
        private val KEY_DEFAULT_SEARCH_RADIUS = intPreferencesKey("default_search_radius")
        private val KEY_MAP_ZOOM_LEVEL = floatPreferencesKey("map_zoom_level")
        private val KEY_SHOW_OPEN_NOW_DEFAULT = booleanPreferencesKey("show_open_now_default")
        private val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        private val KEY_DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
        private val KEY_HOME_RADIUS_METERS = intPreferencesKey("home_radius_meters")
        private val KEY_SELECTED_LOCATION_TYPE = stringPreferencesKey("selected_location_type")
        private val KEY_SELECTED_LOCATION_LAT = doublePreferencesKey("selected_location_lat")
        private val KEY_SELECTED_LOCATION_LNG = doublePreferencesKey("selected_location_lng")
        private val KEY_SELECTED_LOCATION_NAME = stringPreferencesKey("selected_location_name")
        private val KEY_ONBOARDING_THEMES = stringSetPreferencesKey("onboarding_themes")
        private val KEY_ONBOARDING_DIET = stringPreferencesKey("onboarding_diet")
        private val KEY_ONBOARDING_BUDGET = stringPreferencesKey("onboarding_budget")
        private val KEY_ONBOARDING_PARTY = stringPreferencesKey("onboarding_party")
        private val KEY_ONBOARDING_PROFILE_PENDING = booleanPreferencesKey("onboarding_profile_pending")
    }

    data class OnboardingProfileDraft(
        val themes: List<String>,
        val diet: String?,
        val budget: String?,
        val party: String?,
    )
    
    val settings: Flow<UserSettings> = dataStore.data.map { preferences ->
        UserSettings(
            hasCompletedOnboarding = preferences[KEY_ONBOARDING_COMPLETED] ?: false,
            distanceUnit = preferences[KEY_DISTANCE_UNIT]?.let { 
                DistanceUnit.valueOf(it) 
            } ?: DistanceUnit.KILOMETERS,
            lastSearchQuery = preferences[KEY_LAST_SEARCH_QUERY],
            defaultSearchRadius = preferences[KEY_DEFAULT_SEARCH_RADIUS] ?: 5000,
            mapZoomLevel = preferences[KEY_MAP_ZOOM_LEVEL] ?: 14f,
            showOpenNowByDefault = preferences[KEY_SHOW_OPEN_NOW_DEFAULT] ?: false,
            notificationsEnabled = preferences[KEY_NOTIFICATIONS_ENABLED] ?: true,
            darkModeEnabled = preferences[KEY_DARK_MODE_ENABLED] ?: false,
            homeRadiusMeters = preferences[KEY_HOME_RADIUS_METERS] ?: 5000
        )
    }
    
    val hasCompletedOnboarding: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETED] ?: false
    }
    
    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun saveOnboardingProfileDraft(
        themes: Set<String>,
        diet: String?,
        budget: String?,
        party: String?,
    ) {
        dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_THEMES] = themes
            if (diet != null) preferences[KEY_ONBOARDING_DIET] = diet
            else preferences.remove(KEY_ONBOARDING_DIET)
            if (budget != null) preferences[KEY_ONBOARDING_BUDGET] = budget
            else preferences.remove(KEY_ONBOARDING_BUDGET)
            if (party != null) preferences[KEY_ONBOARDING_PARTY] = party
            else preferences.remove(KEY_ONBOARDING_PARTY)
            preferences[KEY_ONBOARDING_PROFILE_PENDING] = true
        }
    }

    suspend fun readPendingOnboardingProfile(): OnboardingProfileDraft? {
        val preferences = dataStore.data.first()
        if (preferences[KEY_ONBOARDING_PROFILE_PENDING] != true) return null
        return OnboardingProfileDraft(
            themes = preferences[KEY_ONBOARDING_THEMES]?.toList() ?: emptyList(),
            diet = preferences[KEY_ONBOARDING_DIET],
            budget = preferences[KEY_ONBOARDING_BUDGET],
            party = preferences[KEY_ONBOARDING_PARTY],
        )
    }

    suspend fun clearPendingOnboardingProfile() {
        dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_PROFILE_PENDING] = false
        }
    }
    
    suspend fun setDistanceUnit(unit: DistanceUnit) {
        dataStore.edit { preferences ->
            preferences[KEY_DISTANCE_UNIT] = unit.name
        }
    }
    
    suspend fun setLastSearchQuery(query: String) {
        dataStore.edit { preferences ->
            preferences[KEY_LAST_SEARCH_QUERY] = query
        }
    }
    
    suspend fun setDefaultSearchRadius(radiusMeters: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_SEARCH_RADIUS] = radiusMeters
        }
    }
    
    suspend fun setMapZoomLevel(zoomLevel: Float) {
        dataStore.edit { preferences ->
            preferences[KEY_MAP_ZOOM_LEVEL] = zoomLevel
        }
    }
    
    suspend fun setShowOpenNowByDefault(show: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_SHOW_OPEN_NOW_DEFAULT] = show
        }
    }
    
    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_NOTIFICATIONS_ENABLED] = enabled
        }
    }
    
    suspend fun setDarkModeEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_DARK_MODE_ENABLED] = enabled
        }
    }

    suspend fun setHomeRadiusMeters(radiusMeters: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_HOME_RADIUS_METERS] = radiusMeters.coerceIn(1000, 30000)
        }
    }

    suspend fun setSelectedLocation(type: String, latitude: Double, longitude: Double, name: String) {
        dataStore.edit { preferences ->
            preferences[KEY_SELECTED_LOCATION_TYPE] = type
            preferences[KEY_SELECTED_LOCATION_LAT] = latitude
            preferences[KEY_SELECTED_LOCATION_LNG] = longitude
            preferences[KEY_SELECTED_LOCATION_NAME] = name
        }
    }

    suspend fun clearSelectedLocation() {
        dataStore.edit { preferences ->
            preferences.remove(KEY_SELECTED_LOCATION_TYPE)
            preferences.remove(KEY_SELECTED_LOCATION_LAT)
            preferences.remove(KEY_SELECTED_LOCATION_LNG)
            preferences.remove(KEY_SELECTED_LOCATION_NAME)
        }
    }

    data class PersistedLocation(
        val type: String,
        val latitude: Double,
        val longitude: Double,
        val name: String
    )

    val selectedLocation: Flow<PersistedLocation?> = dataStore.data.map { preferences ->
        val type = preferences[KEY_SELECTED_LOCATION_TYPE] ?: return@map null
        val lat = preferences[KEY_SELECTED_LOCATION_LAT] ?: return@map null
        val lng = preferences[KEY_SELECTED_LOCATION_LNG] ?: return@map null
        val name = preferences[KEY_SELECTED_LOCATION_NAME] ?: return@map null
        PersistedLocation(type, lat, lng, name)
    }
}
