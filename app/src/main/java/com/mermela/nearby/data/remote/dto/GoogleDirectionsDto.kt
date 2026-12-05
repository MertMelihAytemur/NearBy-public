package com.mermela.nearby.data.remote.dto

import androidx.annotation.Keep
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Keep
data class GoogleDirectionsResponse(
    @SerialName("routes") val routes: List<DirectionsRouteDto>,
    @SerialName("status") val status: String
)

@Serializable
@Keep
data class DirectionsRouteDto(
    @SerialName("overview_polyline") val overviewPolyline: PolylineDto,
    @SerialName("legs") val legs: List<DirectionsLegDto>
)

@Serializable
@Keep
data class DirectionsLegDto(
    @SerialName("distance") val distance: TextValueDto,
    @SerialName("duration") val duration: TextValueDto,
    @SerialName("start_address") val startAddress: String = "",
    @SerialName("end_address") val endAddress: String = ""
)

@Serializable
@Keep
data class TextValueDto(
    @SerialName("text") val text: String,
    @SerialName("value") val value: Int // meters for distance, seconds for duration
)

@Serializable
@Keep
data class PolylineDto(
    @SerialName("points") val points: String
)
