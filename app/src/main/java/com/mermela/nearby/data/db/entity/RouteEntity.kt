package com.mermela.nearby.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Room entity for saved routes.
 */
@Serializable
@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("totalDistanceMeters") val totalDistanceMeters: Double = 0.0,
    @SerialName("createdAt") val createdAt: Long = System.currentTimeMillis(),
    @SerialName("updatedAt") val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Room entity for route stops.
 */
@Serializable
@Entity(
    tableName = "route_stops",
    primaryKeys = ["id", "routeId"]
)
data class RouteStopEntity(
    @SerialName("id") val id: String,
    @SerialName("routeId") val routeId: String,
    @SerialName("order") val order: Int,
    @SerialName("name") val name: String,
    @SerialName("address") val address: String?,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("placeId") val placeId: String?,
    @SerialName("rating") val rating: Double?,
    @SerialName("photoReference") val photoReference: String?,
    @SerialName("distanceFromPrevious") val distanceFromPrevious: Double?
)
