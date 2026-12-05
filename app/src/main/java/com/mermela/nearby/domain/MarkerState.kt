package com.mermela.nearby.domain

/**
 * In-memory marker held by the map layer. Wire-level
 * [com.mermela.nearby.data.MarkerPayload] is the raw input;
 * this adds UI-only fields (layer namespace, highlight state).
 *
 * Layers follow server convention (Faz 0 v1.0 Bölüm 2.8):
 *   - discovery.primary  → bright, current focus
 *   - discovery.similar  → muted, alternative suggestions
 *   - user.saved         → faded with heart icon
 *   - plan.day_N         → numbered, part of an active plan
 */
data class MarkerState(
    val placeId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val photoUrl: String? = null,
    val rating: Double? = null,
    val ratingCount: Int? = null,
    val placeType: String? = null,
    val address: String? = null,
    val layer: String,
    val highlighted: Boolean = false,
    /**
     * Canonical category enum name resolved by the server
     * (PlaceCategoryResolver). Drives marker icon selection on the
     * client; null falls back to placeType + PlaceCategory.fromLabel.
     */
    val category: String? = null,
    /**
     * Anchor of a "near X" query (e.g. user asked "AVM'ye yakın
     * otoparklar" → AVM marker has [isAnchor]=true). Renderer treats
     * anchors as the visual focal point — larger glyph + accent ring —
     * so the user instantly sees what the neighbours are arranged
     * around.
     */
    val isAnchor: Boolean = false,
    val anchorLat: Double? = null,
    val anchorLng: Double? = null,
    val anchorName: String? = null,
    val rationale: String? = null,
    val area: String? = null,
) {
    companion object {
        /**
         * Client-only layer — marker that lands on the map when the
         * user picks a place from the top-bar search autocomplete.
         * Rendered with a distinct teardrop pin + label so it doesn't
         * get visually conflated with the assistant's suggestion
         * bubbles (which use the round category-icon style).
         */
        const val SELECTION_LAYER = "selection"
    }
}
