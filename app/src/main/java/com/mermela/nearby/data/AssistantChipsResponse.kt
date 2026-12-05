package com.mermela.nearby.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AssistantChipsResponse(
    @SerialName("chips") val chips: List<String> = emptyList(),
    @SerialName("starters") val starters: List<String> = emptyList(),
)
