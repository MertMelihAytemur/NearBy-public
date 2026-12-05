package com.mermela.nearby.data.repository

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.core.crash.apiFailure
import com.mermela.nearby.core.crash.runDataOperation
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.mapper.*
import com.mermela.nearby.domain.model.*
import com.mermela.nearby.domain.repository.MapsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MapsRepositoryImpl @Inject constructor(
    private val apiService: NearbyApiService,
    private val crashReporter: CrashReporter
) : MapsRepository {

    override suspend fun searchPlaces(
        query: String,
        latitude: Double,
        longitude: Double,
        zoom: Int
    ): Result<List<MapsPlace>> = withContext(Dispatchers.IO) {
        runDataOperation(
            crashReporter = crashReporter,
            source = "MapsRepositoryImpl.searchPlaces",
            logMessage = "Error in maps search",
            extras = mapOf("query" to query.take(80), "zoom" to zoom.toString())
        ) {
            val response = apiService.mapsSearch(query, latitude, longitude, zoom)
            if (response.success && response.data != null) {
                response.data.toDomain()
            } else {
                throw apiFailure(response.error?.userFacing ?: "Maps search failed")
            }
        }
    }

    override suspend fun getPlaceDetail(
        placeId: String?,
        dataCid: String?
    ): Result<MapsPlaceDetail> = withContext(Dispatchers.IO) {
        runDataOperation(
            crashReporter = crashReporter,
            source = "MapsRepositoryImpl.getPlaceDetail",
            logMessage = "Error fetching maps place detail",
            extras = mapOf("place_id" to (placeId ?: ""), "data_cid" to (dataCid ?: ""))
        ) {
            val response = apiService.mapsDetail(placeId = placeId, dataCid = dataCid)
            if (response.success && response.data != null) {
                response.data.toDomain()
            } else {
                throw apiFailure(response.error?.userFacing ?: "Place detail failed")
            }
        }
    }

    override suspend fun getReviews(
        placeId: String?,
        dataId: String?,
        sortBy: String,
        nextPageToken: String?,
        num: Int?
    ): Result<MapsReviewsResult> = withContext(Dispatchers.IO) {
        runDataOperation(
            crashReporter = crashReporter,
            source = "MapsRepositoryImpl.getReviews",
            logMessage = "Error fetching maps reviews",
            extras = mapOf("place_id" to (placeId ?: ""), "data_id" to (dataId ?: ""))
        ) {
            val response = apiService.mapsReviews(
                placeId = placeId,
                dataId = dataId,
                sortBy = sortBy,
                nextPageToken = nextPageToken,
                num = num
            )
            if (response.success && response.data != null) {
                response.data.toDomain()
            } else {
                throw apiFailure(response.error?.userFacing ?: "Reviews failed")
            }
        }
    }

    override suspend fun getPhotos(
        dataId: String,
        categoryId: String?,
        nextPageToken: String?
    ): Result<MapsPhotosResult> = withContext(Dispatchers.IO) {
        runDataOperation(
            crashReporter = crashReporter,
            source = "MapsRepositoryImpl.getPhotos",
            logMessage = "Error fetching maps photos",
            extras = mapOf("data_id" to dataId, "category_id" to (categoryId ?: ""))
        ) {
            val response = apiService.mapsPhotos(dataId, categoryId, nextPageToken)
            if (response.success && response.data != null) {
                response.data.toDomain()
            } else {
                throw apiFailure(response.error?.userFacing ?: "Photos failed")
            }
        }
    }

    override suspend fun getAutocomplete(
        query: String,
        latitude: Double?,
        longitude: Double?
    ): Result<List<MapsAutocompleteSuggestion>> = withContext(Dispatchers.IO) {
        runDataOperation(
            crashReporter = crashReporter,
            source = "MapsRepositoryImpl.getAutocomplete",
            logMessage = "Error in maps autocomplete",
            extras = mapOf("query" to query.take(80))
        ) {
            val response = apiService.mapsAutocomplete(query, latitude, longitude)
            if (response.success && response.data != null) {
                response.data.toDomain()
            } else {
                throw apiFailure(response.error?.userFacing ?: "Autocomplete failed")
            }
        }
    }

    override suspend fun getDirections(
        startAddr: String,
        endAddr: String,
        travelMode: Int
    ): Result<MapsDirectionsResult> = withContext(Dispatchers.IO) {
        runDataOperation(
            crashReporter = crashReporter,
            source = "MapsRepositoryImpl.getDirections",
            logMessage = "Error fetching maps directions",
            extras = mapOf("travel_mode" to travelMode.toString())
        ) {
            val response = apiService.mapsDirections(startAddr, endAddr, travelMode)
            if (response.success && response.data != null) {
                response.data.toDomain()
            } else {
                throw apiFailure(response.error?.userFacing ?: "Directions failed")
            }
        }
    }
}
