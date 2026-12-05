package com.mermela.nearby.domain.repository

import com.mermela.nearby.domain.model.SavedPlace
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for saved places operations.
 */
interface SavedPlacesRepository {
    
    /**
     * Get all saved places as a Flow.
     */
    fun getSavedPlaces(): Flow<List<SavedPlace>>
    
    /**
     * Get a specific saved place by ID.
     */
    suspend fun getSavedPlace(placeId: String): SavedPlace?
    
    /**
     * Check if a place is saved.
     */
    fun isPlaceSaved(placeId: String): Flow<Boolean>
    
    /**
     * Save a place.
     */
    suspend fun savePlace(savedPlace: SavedPlace)
    
    /**
     * Remove a saved place.
     */
    suspend fun removePlace(placeId: String)
    
    /**
     * Toggle save status of a place.
     */
    suspend fun toggleSavePlace(savedPlace: SavedPlace): Boolean
    
    /**
     * Get count of saved places.
     */
    fun getSavedPlacesCount(): Flow<Int>

    /**
     * Sync saved places with backend.
     */
    suspend fun syncWithBackend()
}
