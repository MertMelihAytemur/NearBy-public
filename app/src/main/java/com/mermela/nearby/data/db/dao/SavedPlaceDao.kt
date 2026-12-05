package com.mermela.nearby.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mermela.nearby.data.db.entity.SavedPlaceEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for saved places.
 */
@Dao
interface SavedPlaceDao {
    
    @Query("SELECT * FROM saved_places ORDER BY savedAt DESC")
    fun getAllSavedPlaces(): Flow<List<SavedPlaceEntity>>
    
    @Query("SELECT * FROM saved_places WHERE placeId = :placeId")
    suspend fun getSavedPlaceById(placeId: String): SavedPlaceEntity?
    
    @Query("SELECT EXISTS(SELECT 1 FROM saved_places WHERE placeId = :placeId)")
    fun isPlaceSaved(placeId: String): Flow<Boolean>
    
    @Query("SELECT COUNT(*) FROM saved_places")
    fun getSavedPlacesCount(): Flow<Int>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPlace(savedPlace: SavedPlaceEntity)
    
    @Query("DELETE FROM saved_places WHERE placeId = :placeId")
    suspend fun deleteSavedPlace(placeId: String)
    
    @Query("DELETE FROM saved_places")
    suspend fun deleteAllSavedPlaces()

    //clear all
    @Query("DELETE FROM saved_places")
    suspend fun clearAll()
}
