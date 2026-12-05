package com.mermela.nearby.domain.repository

import com.mermela.nearby.domain.model.*

/**
 * Repository interface for native maps operations.
 * All endpoints return provider-native data directly.
 */
interface MapsRepository {

    suspend fun searchPlaces(
        query: String,
        latitude: Double,
        longitude: Double,
        zoom: Int = 14
    ): Result<List<MapsPlace>>

    suspend fun getPlaceDetail(
        placeId: String? = null,
        dataCid: String? = null
    ): Result<MapsPlaceDetail>

    suspend fun getReviews(
        placeId: String? = null,
        dataId: String? = null,
        sortBy: String = "qualityScore",
        nextPageToken: String? = null,
        num: Int? = null
    ): Result<MapsReviewsResult>

    suspend fun getPhotos(
        dataId: String,
        categoryId: String? = null,
        nextPageToken: String? = null
    ): Result<MapsPhotosResult>

    suspend fun getAutocomplete(
        query: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Result<List<MapsAutocompleteSuggestion>>

    suspend fun getDirections(
        startAddr: String,
        endAddr: String,
        travelMode: Int = 0
    ): Result<MapsDirectionsResult>
}
