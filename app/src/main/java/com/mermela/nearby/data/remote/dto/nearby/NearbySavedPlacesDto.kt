package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request to save a place - matches backend SavePlaceRequest.
 */
@Serializable
data class RemoteSavePlaceRequest(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("address") val address: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("photoReference") val photoReference: String? = null,
    @SerialName("note") val note: String? = null
)

/**
 * Response for saved place - matches backend SavedPlaceResponse.
 */
@Serializable
data class RemoteSavedPlaceResponse(
    @SerialName("id") val id: String,
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("address") val address: String? = null,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("photoReference") val photoReference: String? = null,
    @SerialName("note") val note: String? = null,
    @SerialName("savedAt") val savedAt: Long
)

/**
 * Response for checking saved status.
 */
@Serializable
data class RemotePlaceSavedStatus(
    @SerialName("placeId") val placeId: String,
    @SerialName("isSaved") val isSaved: Boolean,
    @SerialName("savedPlaceId") val savedPlaceId: String? = null
)

/**
 * List of saved places response.
 */
@Serializable
data class RemoteSavedPlacesListResponse(
    @SerialName("places") val places: List<RemoteSavedPlaceResponse>,
    @SerialName("totalCount") val totalCount: Int
)
