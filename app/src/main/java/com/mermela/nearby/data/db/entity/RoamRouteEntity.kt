package com.mermela.nearby.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "roam_routes")
data class RoamRouteEntity(
    @PrimaryKey
    @SerialName("sessionId") val sessionId: String,
    @SerialName("startedAtMillis") val startedAtMillis: Long,
    @SerialName("endsAtMillis") val endsAtMillis: Long,
    @SerialName("completedAtMillis") val completedAtMillis: Long? = null,
    @SerialName("status") val status: String,
    @SerialName("plannedDurationMin") val plannedDurationMin: Int = 0,
    @SerialName("totalDistanceMeters") val totalDistanceMeters: Double = 0.0,
    @SerialName("createdAt") val createdAt: Long = System.currentTimeMillis(),
    @SerialName("updatedAt") val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "roam_route_points",
    indices = [Index("sessionId")],
)
data class RoamRoutePointEntity(
    @PrimaryKey(autoGenerate = true)
    @SerialName("pointId") val pointId: Long = 0,
    @SerialName("sessionId") val sessionId: String,
    @SerialName("seq") val seq: Int,
    @SerialName("lat") val lat: Double,
    @SerialName("lng") val lng: Double,
    @SerialName("accuracyM") val accuracyM: Double? = null,
    @SerialName("tsMillis") val tsMillis: Long,
)

@Entity(
    tableName = "roam_discoveries",
    primaryKeys = ["sessionId", "placeId"],
)
data class RoamLocalDiscoveryEntity(
    val sessionId: String,
    val placeId: String,
    val name: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val category: String? = null,
    val distanceM: Double? = null,
    val rating: Double? = null,
    val ratingCount: Int? = null,
    val photo: String? = null,
    val address: String? = null,
    val discoveredAt: String,
)
