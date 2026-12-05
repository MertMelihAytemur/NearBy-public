package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EntitlementsDto(
    @SerialName("isPremium") val isPremium: Boolean = false,
    @SerialName("limits") val limits: Map<String, ActionUsageDto> = emptyMap(),
)

@Serializable
data class ActionUsageDto(
    @SerialName("limit") val limit: Int = 0,
    @SerialName("used") val used: Int = 0,
    @SerialName("remaining") val remaining: Int = 0,
    @SerialName("reached") val reached: Boolean = false,
)
