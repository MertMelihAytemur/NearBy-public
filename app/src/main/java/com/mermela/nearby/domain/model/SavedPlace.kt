package com.mermela.nearby.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Domain model for a saved/favorite place.
 */
@Serializable
data class SavedPlace(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("address") val address: String?,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("rating") val rating: Double?,
    @SerialName("photoReferences") val photoReferences: List<String> = emptyList(),
    @SerialName("savedAt") val savedAt: Long = System.currentTimeMillis(),
    @SerialName("note") val note: String? = null
) {
    val latLng: LatLng get() = LatLng(latitude, longitude)
}
