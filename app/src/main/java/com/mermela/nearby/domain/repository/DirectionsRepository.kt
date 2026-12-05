package com.mermela.nearby.domain.repository

import androidx.annotation.Keep
import com.mermela.nearby.domain.model.LatLng
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

interface DirectionsRepository {
    suspend fun getRoute(
        origin: LatLng,
        destination: LatLng,
        waypoints: List<LatLng>
    ): Result<RouteResult>
}

@Serializable
@Keep
data class RouteResult(
    @SerialName("polylinePoints") val polylinePoints: List<LatLng>,
    @SerialName("totalDistanceMeters") val totalDistanceMeters: Int,
    @SerialName("totalDurationSeconds") val totalDurationSeconds: Int,
    @SerialName("legs") val legs: List<RouteLeg>
)

@Serializable
@Keep
data class RouteLeg(
    @SerialName("distanceMeters") val distanceMeters: Int,
    @SerialName("durationSeconds") val durationSeconds: Int,
    @SerialName("endAddress") val endAddress: String
)
