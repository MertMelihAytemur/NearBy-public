package com.mermela.nearby.data.db.entity

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Room entity for saved places.
 */
@Serializable
@Keep
@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("address") val address: String?,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("rating") val rating: Double?,
    @SerialName("photoReference") val photoReference: String?,
    @SerialName("savedAt") val savedAt: Long = System.currentTimeMillis(),
    @SerialName("note") val note: String? = null
)
