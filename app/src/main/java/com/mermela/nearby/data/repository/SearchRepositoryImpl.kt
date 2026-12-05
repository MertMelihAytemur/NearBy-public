package com.mermela.nearby.data.repository

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.db.dao.RecentSearchDao
import com.mermela.nearby.data.db.entity.RecentSearchEntity
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.RemoteAddRecentSearchRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteSearchType
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.repository.SearchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepositoryImpl @Inject constructor(
    private val recentSearchDao: RecentSearchDao,
    private val apiService: NearbyApiService,
    private val crashReporter: CrashReporter
) : SearchRepository {

    override fun getRecentSearches(limit: Int): Flow<List<String>> {
        return recentSearchDao.getRecentSearches(limit).map { entities ->
            entities.map { it.query }
        }
    }

    override suspend fun addRecentSearch(query: String, location: LatLng?) {
        try {
            // Local save
            recentSearchDao.insertSearch(RecentSearchEntity(query = query))
            recentSearchDao.trimOldSearches()

            // Backend sync
            apiService.addRecentSearch(
                RemoteAddRecentSearchRequest(
                    query = query,
                    searchType = RemoteSearchType.TEXT,
                    latitude = location?.latitude,
                    longitude = location?.longitude
                )
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to sync recent search to backend")
            crashReporter.recordHandledException(
                throwable = e,
                source = "SearchRepositoryImpl.addRecentSearch",
                extras = mapOf("query" to query.take(80))
            )
        }
    }

    override suspend fun deleteRecentSearch(id: String) {
        // Implementation for deleting specific search if needed
    }

    override suspend fun clearRecentSearches() {
        try {
            recentSearchDao.clearAllSearches()
            apiService.clearRecentSearches()
        } catch (e: Exception) {
            Timber.e(e, "Failed to clear recent searches on backend")
            crashReporter.recordHandledException(
                throwable = e,
                source = "SearchRepositoryImpl.clearRecentSearches"
            )
        }
    }

    override suspend fun syncWithBackend() {
        try {
            val response = apiService.getRecentSearches()
            if (response.success && response.data != null) {
                // Update local DB with backend data
                // For now, simple approach: replace local if backend has data
                recentSearchDao.clearAllSearches()
                response.data.searches.forEach { 
                    recentSearchDao.insertSearch(RecentSearchEntity(query = it.query))
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to sync recent searches from backend")
            crashReporter.recordHandledException(
                throwable = e,
                source = "SearchRepositoryImpl.syncWithBackend"
            )
        }
    }
}
