package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteGoogleEventsResponse(
    @SerialName("events") val events: List<RemoteGoogleEvent> = emptyList()
)

@Serializable
data class RemoteGoogleEvent(
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("startDate") val startDate: String? = null,
    @SerialName("when") val `when`: String? = null,
    @SerialName("address") val address: List<String> = emptyList(),
    @SerialName("link") val link: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null,
    @SerialName("image") val image: String? = null,
    @SerialName("venue") val venue: RemoteGoogleEventVenue? = null,
    @SerialName("ticketInfo") val ticketInfo: List<RemoteGoogleEventTicket> = emptyList()
)

@Serializable
data class RemoteGoogleEventVenue(
    @SerialName("name") val name: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviews") val reviews: Int? = null,
    @SerialName("link") val link: String? = null
)

@Serializable
data class RemoteGoogleEventTicket(
    @SerialName("source") val source: String? = null,
    @SerialName("link") val link: String? = null,
    @SerialName("linkType") val linkType: String? = null
)
