package com.mermela.nearby.data.collections

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire shapes for the assistant v2 place-collections endpoints
 * (collections index + per-type list + places/viewed + places/saved).
 * One-to-one mirror of the server's `com.nearby.assistant.places` —
 * field names + enum strings must stay byte-identical.
 */

@Serializable
data class CollectionSummaryDto(
    @SerialName("type") val type: String,
    @SerialName("count") val count: Int,
    @SerialName("thumbnailUrls") val thumbnailUrls: List<String>,
)

@Serializable
data class CollectionsResponseDto(
    @SerialName("collections") val collections: List<CollectionSummaryDto>,
)

@Serializable
data class CollectionPlaceItemDto(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("thumbnailUrl") val thumbnailUrl: String? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
)

@Serializable
data class CollectionListResponseDto(
    @SerialName("type") val type: String,
    @SerialName("items") val items: List<CollectionPlaceItemDto>,
    @SerialName("nextOffset") val nextOffset: Int? = null,
)

/**
 * Used by `POST /v2/assistant/places/viewed` and the upsert side of
 * `POST /v2/assistant/places/saved`. Carries every denormalized field
 * the server needs to render the Favoriler list without re-fetching
 * Google Places — the client is the only caller that has lat/lng +
 * thumbnail in hand at the moment of the event, so we send them.
 */
@Serializable
data class PlaceUpsertRequestDto(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("thumbnailUrl") val thumbnailUrl: String? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
)

@Serializable
data class SaveToggleRequestDto(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("thumbnailUrl") val thumbnailUrl: String? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("saved") val saved: Boolean,
)
