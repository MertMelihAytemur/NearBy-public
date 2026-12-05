package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VisualSearchResponse(
    @SerialName("job_id") val jobId: String,
    @SerialName("status") val status: String,
    @SerialName("progress") val progress: String? = null,
    @SerialName("main_location") val mainLocation: DetectedLocationDto? = null,
    @SerialName("alternatives") val alternatives: List<DetectedLocationDto> = emptyList(),
    @SerialName("keywords") val keywords: List<String> = emptyList(),
    @SerialName("ai_reasoning") val aiReasoning: String? = null,
    @SerialName("similar_places") val similarPlaces: List<NearbyPlaceDto> = emptyList(),
    @SerialName("error") val error: String? = null
)

@Serializable
data class VisualSearchHistoryResponse(
    @SerialName("searches") val searches: List<VisualSearchHistoryItemDto> = emptyList()
)

@Serializable
data class VisualSearchHistoryItemDto(
    @SerialName("job_id") val jobId: String,
    @SerialName("input_type") val inputType: String,
    @SerialName("status") val status: String,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("main_location") val mainLocation: DetectedLocationDto? = null,
    @SerialName("keywords") val keywords: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: Long,
    @SerialName("completed_at") val completedAt: Long? = null
)

@Serializable
data class DetectedLocationDto(
    @SerialName("name") val name: String,
    @SerialName("address") val address: String,
    @SerialName("lat") val lat: Double? = null,
    @SerialName("lng") val lng: Double? = null,
    @SerialName("confidence") val confidence: Double = 0.0,
    @SerialName("place_types") val placeTypes: List<String> = emptyList()
)

@Serializable
data class VisualSearchLinkRequest(
    @SerialName("url") val url: String
)
