package com.mermela.nearby.domain.repository

import kotlinx.coroutines.flow.Flow
import com.mermela.nearby.domain.model.LatLng

/**
 * Repository interface for Search History.
 */
interface SearchRepository {
    fun getRecentSearches(limit: Int = 20): Flow<List<String>>
    suspend fun addRecentSearch(query: String, location: LatLng? = null)
    suspend fun deleteRecentSearch(id: String)
    suspend fun clearRecentSearches()
    suspend fun syncWithBackend()
}
