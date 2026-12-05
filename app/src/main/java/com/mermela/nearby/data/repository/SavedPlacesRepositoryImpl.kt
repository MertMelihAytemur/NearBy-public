package com.mermela.nearby.data.repository

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.db.dao.SavedPlaceDao
import com.mermela.nearby.domain.mapper.toDomain
import com.mermela.nearby.domain.mapper.toDomainList
import com.mermela.nearby.domain.mapper.toDomainSavedList
import com.mermela.nearby.domain.mapper.toEntity
import com.mermela.nearby.domain.mapper.toSaveRequest
import com.mermela.nearby.data.remote.PremiumRequiredException
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.domain.model.SavedPlace
import com.mermela.nearby.domain.repository.SavedPlacesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of SavedPlacesRepository using Room database.
 */
@Singleton
class SavedPlacesRepositoryImpl @Inject constructor(
    private val savedPlaceDao: SavedPlaceDao,
    private val apiService: NearbyApiService,
    private val crashReporter: CrashReporter
) : SavedPlacesRepository {
    
    override fun getSavedPlaces(): Flow<List<SavedPlace>> {
        // Return from local DB for immediate UI response
        return savedPlaceDao.getAllSavedPlaces().map { it.toDomainList() }
    }
    
    override suspend fun getSavedPlace(placeId: String): SavedPlace? {
        return savedPlaceDao.getSavedPlaceById(placeId)?.toDomain()
    }
    
    override fun isPlaceSaved(placeId: String): Flow<Boolean> {
        return savedPlaceDao.isPlaceSaved(placeId)
    }
    
    override suspend fun savePlace(savedPlace: SavedPlace) {
        try {
            // First save to local DB
            savedPlaceDao.insertSavedPlace(savedPlace.toEntity())
            
            // Then sync to backend
            apiService.savePlace(savedPlace.toSaveRequest())
        } catch (e: Exception) {
            Timber.e(e, "Failed to sync saved place to backend")
            crashReporter.recordHandledException(
                throwable = e,
                source = "SavedPlacesRepositoryImpl.savePlace",
                extras = mapOf("place_id" to savedPlace.placeId)
            )
        }
    }
    
    override suspend fun removePlace(placeId: String) {
        try {
            // Remove from local DB
            savedPlaceDao.deleteSavedPlace(placeId)
            
            // Remove from backend
            apiService.deleteSavedPlaceByPlaceId(placeId)
        } catch (e: Exception) {
            Timber.e(e, "Failed to sync unsave to backend")
            crashReporter.recordHandledException(
                throwable = e,
                source = "SavedPlacesRepositoryImpl.removePlace",
                extras = mapOf("place_id" to placeId)
            )
        }
    }
    
    override suspend fun toggleSavePlace(savedPlace: SavedPlace): Boolean {
        return try {
            val response = apiService.toggleSavePlace(savedPlace.toSaveRequest())
            if (response.success && response.data != null) {
                if (response.data.isSaved) {
                    savedPlaceDao.insertSavedPlace(savedPlace.toEntity())
                } else {
                    savedPlaceDao.deleteSavedPlace(savedPlace.placeId)
                }
                response.data.isSaved
            } else {
                if (response.error?.code == "PREMIUM_REQUIRED") {
                    throw PremiumRequiredException(response.error.message)
                }
                // Fallback to local only if backend fails
                val existing = savedPlaceDao.getSavedPlaceById(savedPlace.placeId)
                if (existing != null) {
                    savedPlaceDao.deleteSavedPlace(savedPlace.placeId)
                    false
                } else {
                    savedPlaceDao.insertSavedPlace(savedPlace.toEntity())
                    true
                }
            }
        } catch (e: PremiumRequiredException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 403) {
                throw PremiumRequiredException()
            }
            Timber.e(e, "Error toggling save place")
            crashReporter.recordHandledException(
                throwable = e,
                source = "SavedPlacesRepositoryImpl.toggleSavePlace",
                extras = mapOf("place_id" to savedPlace.placeId)
            )
            false
        } catch (e: Exception) {
            Timber.e(e, "Error toggling save place")
            crashReporter.recordHandledException(
                throwable = e,
                source = "SavedPlacesRepositoryImpl.toggleSavePlace",
                extras = mapOf("place_id" to savedPlace.placeId)
            )
            false
        }
    }
    
    override fun getSavedPlacesCount(): Flow<Int> {
        return savedPlaceDao.getSavedPlacesCount()
    }

    /**
     * Fetch all saved places from backend and sync to local DB.
     */
    override suspend fun syncWithBackend() {
        try {
            val response = apiService.getSavedPlaces(limit = 1000)
            if (response.success && response.data != null) {
                val remotePlaces = response.data.places.toDomainSavedList()
                // Replace all local with remote
                savedPlaceDao.clearAll()
                remotePlaces.forEach { 
                    savedPlaceDao.insertSavedPlace(it.toEntity())
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to sync all saved places from backend")
            crashReporter.recordHandledException(
                throwable = e,
                source = "SavedPlacesRepositoryImpl.syncWithBackend"
            )
        }
    }
}
