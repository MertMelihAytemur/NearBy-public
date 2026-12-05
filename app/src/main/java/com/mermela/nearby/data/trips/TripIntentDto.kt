package com.mermela.nearby.data.trips

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TripIntentSubmitRequest(
    @SerialName("conversationId") val conversationId: String? = null,
    @SerialName("destination") val destination: String,
    @SerialName("durationDays") val durationDays: Int? = null,
    @SerialName("startDate") val startDate: String? = null,
    @SerialName("party") val party: String? = null,
    @SerialName("partySize") val partySize: Int? = null,
    @SerialName("budget") val budget: String? = null,
    @SerialName("interests") val interests: List<String> = emptyList(),
    @SerialName("pace") val pace: String? = null,
    @SerialName("diet") val diet: String? = null,
    @SerialName("language") val language: String? = null,
)

@Serializable
data class TripIntentCancelRequest(
    @SerialName("conversationId") val conversationId: String? = null,
)

@Serializable
data class TripIntentCancelResponse(
    @SerialName("ok") val ok: Boolean = false,
    @SerialName("conversationId") val conversationId: String? = null,
    @SerialName("assistantText") val assistantText: String? = null,
)
