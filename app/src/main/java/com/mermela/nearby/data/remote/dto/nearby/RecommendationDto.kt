package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class RecommendationDto(
    val id: String,
    val type: String,
    val titleKey: String,
    val titleVars: JsonObject,
    val subtitleKey: String? = null,
    val subtitleVars: JsonObject,
    val payload: JsonObject,
    val source: String,
    val status: String,
    val createdAt: String,
    val expiresAt: String,
)

@Serializable
data class RecommendationListResponse(
    val items: List<RecommendationDto>,
    val unreadCount: Int,
)

@Serializable
data class RecommendationPatchRequest(
    val status: String,
)
