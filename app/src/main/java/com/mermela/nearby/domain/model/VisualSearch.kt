package com.mermela.nearby.domain.model

data class VisualSearchResult(
    val jobId: String,
    val status: VisualSearchStatus,
    val progress: String? = null,
    val mainLocation: DetectedLocation? = null,
    val alternatives: List<DetectedLocation> = emptyList(),
    val keywords: List<String> = emptyList(),
    val aiReasoning: String? = null,
    val error: String? = null
)

data class DetectedLocation(
    val name: String,
    val address: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val confidence: Double = 0.0,
    val placeTypes: List<String> = emptyList()
) {
    val latLng: LatLng?
        get() = if (lat != null && lng != null) LatLng(lat, lng) else null
}

enum class VisualSearchStatus {
    QUEUED, PROCESSING, COMPLETED, FAILED;

    companion object {
        fun fromString(s: String): VisualSearchStatus = when (s.lowercase()) {
            "queued" -> QUEUED
            "processing" -> PROCESSING
            "completed" -> COMPLETED
            "failed" -> FAILED
            else -> FAILED
        }
    }
}
