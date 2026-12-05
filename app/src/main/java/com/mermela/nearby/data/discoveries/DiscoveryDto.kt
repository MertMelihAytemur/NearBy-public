package com.mermela.nearby.data.discoveries

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire shapes for the v2 assistant discoveries (Keşifler) endpoints. One-to-one
 * mirror of the server's `com.nearby.assistant.discoveries` — field names must
 * stay identical.
 */

@Serializable
data class DiscoveryItemDto(
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("name") val name: String,
    @SerialName("blurb") val blurb: String,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("photoUrl") val photoUrl: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("category") val category: String? = null,
)

@Serializable
data class DiscoveryReferenceDto(
    @SerialName("title") val title: String? = null,
    @SerialName("url") val url: String,
    @SerialName("source") val source: String? = null,
)

@Serializable
data class CreateDiscoveryRequestDto(
    @SerialName("title") val title: String,
    @SerialName("intro") val intro: String? = null,
    @SerialName("items") val items: List<DiscoveryItemDto> = emptyList(),
    @SerialName("coverPhotoUrl") val coverPhotoUrl: String? = null,
    @SerialName("language") val language: String? = null,
)

@Serializable
data class AssistantDiscoveryDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("intro") val intro: String? = null,
    @SerialName("coverPhotoUrl") val coverPhotoUrl: String? = null,
    @SerialName("items") val items: List<DiscoveryItemDto> = emptyList(),
    @SerialName("references") val references: List<DiscoveryReferenceDto> = emptyList(),
    @SerialName("language") val language: String = "tr",
    @SerialName("createdAt") val createdAt: String? = null,
    @SerialName("updatedAt") val updatedAt: String? = null,
)

@Serializable
data class DiscoveryListItemDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("itemCount") val itemCount: Int,
    @SerialName("coverPhotoUrl") val coverPhotoUrl: String? = null,
    @SerialName("photoUrls") val photoUrls: List<String> = emptyList(),
    @SerialName("updatedAt") val updatedAt: String? = null,
)

@Serializable
data class DiscoveryListResponseDto(
    @SerialName("discoveries") val discoveries: List<DiscoveryListItemDto> = emptyList(),
)
