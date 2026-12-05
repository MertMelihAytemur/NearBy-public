package com.mermela.nearby.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mermela.nearby.data.db.entity.RecentSearchEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for recent searches.
 */
@Dao
interface RecentSearchDao {
    
    @Query("SELECT * FROM recent_searches ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentSearches(limit: Int = 10): Flow<List<RecentSearchEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(search: RecentSearchEntity)
    
    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteSearch(query: String)
    
    @Query("DELETE FROM recent_searches")
    suspend fun clearAllSearches()
    
    @Query("DELETE FROM recent_searches WHERE query NOT IN (SELECT query FROM recent_searches ORDER BY timestamp DESC LIMIT :limit)")
    suspend fun trimOldSearches(limit: Int = 10)
}
