package com.mermela.nearby.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire shape of `POST /v2/assistant/chat`. Mirrors the server's
 * `com.nearby.assistant.routes.ChatRequest`. Field names match the
 * server contract; do not rename without updating the server.
 */
@Serializable
data class AssistantChatRequest(
    /**
     * If null, server creates a new conversation and echoes the id in the
     * first `turn_started` event. If non-null, server appends to the
     * existing thread.
     */
    @SerialName("conversationId") val conversationId: String? = null,

    /** The user's new message for this turn. */
    @SerialName("userMessage") val userMessage: String,

    /**
     * Client-pushed world state for this turn. Optional; the assistant
     * will still call `get_world_state` when it needs to be sure.
     */
    @SerialName("worldState") val worldState: ClientWorldState? = null,

    /**
     * Multi-party hint (Faz 5+, slot reserved). Default SOLO.
     */
    @SerialName("partyContext") val partyContext: PartyContextHint? = null,

    /**
     * Non-text user actions (e.g. picking a place from the top-bar
     * search). When present, the server synthesizes an internal prompt
     * fragment so the assistant can react to the action even when
     * [userMessage] is blank. The client does NOT render a user
     * bubble for events — the assistant's response is what surfaces.
     */
    @SerialName("clientEvent") val clientEvent: ClientEvent? = null,

    /**
     * ISO-639-1 code of the user's current app language (tr, en, de, …)
     * pulled from [com.mermela.nearby.core.language.LanguagePreferences].
     * Server uses it to localise the system prompt + tool status
     * messages. Optional for backward compatibility — older client
     * builds that omit it get the legacy Turkish default.
     */
    @SerialName("language") val language: String? = null,
)

/**
 * Wire shape for client-originated user actions. Single concrete
 * data class (rather than a sealed hierarchy) keeps the JSON contract
 * trivial and the server-side discriminator a string check on [type].
 * Add optional fields as more action types land.
 *
 * Known types so far:
 *   - `place_selected` — user picked a place from the top-bar search;
 *     payload carries placeId + display strings + coords.
 */
@Serializable
data class ClientEvent(
    @SerialName("type") val type: String,
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("secondaryText") val secondaryText: String? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    /**
     * Recommendation pool id from a `notification_tap` event — the
     * server resolves it to the pre-built place batch, surfaces the
     * markers, and runs an intro turn referencing them. Null for
     * every other event type.
     */
    @SerialName("notificationId") val notificationId: String? = null,
)

@Serializable
data class ClientWorldState(
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("locationAccuracyMeters") val locationAccuracyMeters: Int? = null,
    /** Device clock; server prefers its own if drift > 10min. */
    @SerialName("clientTimestamp") val clientTimestamp: String? = null,
    @SerialName("mapViewport") val mapViewport: MapViewportHint? = null,
    @SerialName("cityName") val cityName: String? = null,
)

@Serializable
data class MapViewportHint(
    @SerialName("centerLat") val centerLat: Double,
    @SerialName("centerLng") val centerLng: Double,
    @SerialName("zoom") val zoom: Int,
    @SerialName("bboxMinLat") val bboxMinLat: Double? = null,
    @SerialName("bboxMinLng") val bboxMinLng: Double? = null,
    @SerialName("bboxMaxLat") val bboxMaxLat: Double? = null,
    @SerialName("bboxMaxLng") val bboxMaxLng: Double? = null,
)

@Serializable
data class PartyContextHint(
    @SerialName("activeParty") val activeParty: String = "SOLO",
    @SerialName("partyMemberIds") val partyMemberIds: List<String> = emptyList(),
)
