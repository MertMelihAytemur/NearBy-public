package com.mermela.nearby.data.roam

import kotlinx.serialization.Serializable

const val ROAM_EXPORT_SCHEMA_VERSION = 1

@Serializable
data class RoamExportBundle(
    val schemaVersion: Int = ROAM_EXPORT_SCHEMA_VERSION,
    val exportedAtMillis: Long,
    val sessions: List<RoamExportSession>,
)

@Serializable
data class RoamExportSession(
    val sessionId: String,
    val startedAtMillis: Long,
    val endsAtMillis: Long,
    val completedAtMillis: Long? = null,
    val status: String,
    val plannedDurationMin: Int,
    val totalDistanceMeters: Double,
    val points: List<RoamExportPoint>,
    val discoveries: List<RoamExportDiscovery>,
)

@Serializable
data class RoamExportPoint(
    val seq: Int,
    val lat: Double,
    val lng: Double,
    val accuracyM: Double? = null,
    val tsMillis: Long,
)

@Serializable
data class RoamExportDiscovery(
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
