package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.Serializable

@Serializable
data class AnalyticsEventRequest(
    val name: String,
    val occurredAt: Long,
    val parameters: Map<String, String> = emptyMap()
)

@Serializable
data class AnalyticsEventResponse(
    val accepted: Boolean = true
)
