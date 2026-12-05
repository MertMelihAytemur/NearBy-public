package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Directions request - matches backend DirectionsRequest.
 */
@Serializable
data class RemoteDirectionsRequest(
    @SerialName("origin") val origin: NearbyLatLng,
    @SerialName("destination") val destination: NearbyLatLng,
    @SerialName("waypoints") val waypoints: List<NearbyLatLng> = emptyList(),
    @SerialName("mode") val mode: RemoteTravelMode = RemoteTravelMode.DRIVING,
    @SerialName("optimize") val optimize: Boolean = true
)

@Serializable
enum class RemoteTravelMode {
    @SerialName("driving") DRIVING,
    @SerialName("walking") WALKING,
    @SerialName("bicycling") BICYCLING,
    @SerialName("transit") TRANSIT
}

/**
 * Route result - matches backend RouteResult.
 */
@Serializable
data class RemoteRouteResult(
    @SerialName("polylinePoints") val polylinePoints: List<NearbyLatLng>,
    @SerialName("totalDistanceMeters") val totalDistanceMeters: Int,
    @SerialName("totalDurationSeconds") val totalDurationSeconds: Int,
    @SerialName("legs") val legs: List<RemoteRouteLeg>
)

/**
 * Route leg - matches backend RouteLeg.
 */
@Serializable
data class RemoteRouteLeg(
    @SerialName("distanceMeters") val distanceMeters: Int,
    @SerialName("durationSeconds") val durationSeconds: Int,
    @SerialName("endAddress") val endAddress: String
)
