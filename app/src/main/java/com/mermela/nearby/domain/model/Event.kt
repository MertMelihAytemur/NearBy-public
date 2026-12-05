package com.mermela.nearby.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Event(
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("startDate") val startDate: String? = null,
    @SerialName("when") val `when`: String? = null,
    @SerialName("address") val address: List<String> = emptyList(),
    @SerialName("link") val link: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null,
    @SerialName("image") val image: String? = null,
    @SerialName("venueName") val venueName: String? = null,
    @SerialName("venueRating") val venueRating: Double? = null,
    @SerialName("venueReviews") val venueReviews: Int? = null,
    @SerialName("venueLink") val venueLink: String? = null,
    @SerialName("ticketSources") val ticketSources: List<EventTicket> = emptyList()
) {
    val displayAddress: String
        get() = address.joinToString(", ")

    val bestImageUrl: String?
        get() = image ?: thumbnail
}

@Serializable
data class EventTicket(
    @SerialName("source") val source: String? = null,
    @SerialName("link") val link: String? = null,
    @SerialName("linkType") val linkType: String? = null
)
