package com.mermela.nearby.ui.screens.favorites

import androidx.annotation.StringRes
import com.mermela.nearby.R

/**
 * The three vertically-stacked groups on the Favoriler surface.
 * Mirrors the server's `user_place_collections.collectionType` enum
 * once the V26 migration lands; for v1 client (mock data) the same
 * symbols are used so the wire-up step has no enum-mapping work.
 */
enum class CollectionType(@StringRes val titleRes: Int) {
    SAVED(R.string.collection_title_saved),
    CHAT_HISTORY(R.string.collection_title_chat_history),
    RECENTLY_VIEWED(R.string.collection_title_recently_viewed),
}

/**
 * One group's summary as it lands on the Favoriler index screen —
 * up to 4 thumbnail URLs (server fills with the most-recent 4) and
 * a total count. Mock-data record for v1 client; the same shape
 * comes off the wire once `GET /v2/assistant/collections` is up.
 */
data class CollectionSummary(
    val type: CollectionType,
    val count: Int,
    val thumbnailUrls: List<String>,
)

/**
 * A single place row inside the per-collection list screen. Server
 * version lands later with the same field set.
 */
data class CollectionPlace(
    val placeId: String,
    val name: String,
    val subtitle: String?,
    val thumbnailUrl: String?,
    val latitude: Double? = null,
    val longitude: Double? = null,
)
