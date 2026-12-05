package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.Serializable

@Serializable
data class RoamStartRequest(
    val categories: List<String>,
    val maxRadiusM: Int,
    val durationMin: Int,
    val notifyEnabled: Boolean = true,
    val notifyIntervalMin: Int = 30,
)

@Serializable
data class RoamSessionDto(
    val id: String,
    val status: String,
    val startedAt: String,
    val endsAt: String,
    val plannedDurationMin: Int,
    val categories: List<String>,
    val maxRadiusM: Int,
    val notifyEnabled: Boolean,
    val notifyIntervalMin: Int,
    val discoveryCount: Int,
    val thumbnailUrls: List<String> = emptyList(),
)

@Serializable
data class RoamPingPoint(
    val lat: Double,
    val lng: Double,
    val accuracyM: Double? = null,
    val ts: String? = null,
)

@Serializable
data class RoamPingBatchRequest(
    val pings: List<RoamPingPoint>,
)

@Serializable
data class RoamPingBatchResponse(
    val accepted: Int,
    val sessionStatus: String,
    val newDiscoveries: Int,
)

@Serializable
data class RoamDiscoveryDto(
    val id: String,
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

@Serializable
data class RoamTimelineResponse(
    val session: RoamSessionDto,
    val discoveries: List<RoamDiscoveryDto>,
    val recentPings: List<RoamPingPoint>,
)

@Serializable
data class RoamSessionListResponse(
    val items: List<RoamSessionDto>,
)

@Serializable
data class RoamConsentRequest(
    val version: String,
    val locale: String? = null,
)

@Serializable
data class RoamConsentDto(
    val version: String,
    val givenAt: String,
    val active: Boolean,
)

@Serializable
data class RoamHistoryDiscoveriesResponse(
    val items: List<RoamDiscoveryDto>,
)
