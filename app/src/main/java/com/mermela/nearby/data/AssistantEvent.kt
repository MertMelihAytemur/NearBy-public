package com.mermela.nearby.data

import com.mermela.nearby.core.dialog.RemoteDialog
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Wire-format events emitted by the server's `POST /v2/assistant/chat` SSE
 * stream. The names below mirror the server `event: <name>` line verbatim
 * (snake_case) — the SSE parser dispatches by that name and deserializes
 * the matching `data: {json}` line into the type here.
 *
 * Server-side source of truth:
 *   `com.nearby.assistant.streaming.AssistantEvent` (server repo,
 *   ~/Desktop/nearbyserver). Keep the two in sync — any new event or
 *   field added there needs a matching addition here, and vice versa.
 */
sealed interface AssistantEvent {

    val eventName: String

    @Serializable
    data class TurnStarted(
        @SerialName("turnId") val turnId: String,
        @SerialName("conversationId") val conversationId: String,
        @SerialName("timestamp") val timestamp: String,
    ) : AssistantEvent {
        override val eventName: String get() = "turn_started"
    }

    @Serializable
    data class Thinking(
        @SerialName("status") val status: String,
    ) : AssistantEvent {
        override val eventName: String get() = "thinking"
    }

    @Serializable
    data class ToolInvoked(
        @SerialName("tool") val tool: String,
        @SerialName("status") val status: String,
        @SerialName("argsPreview") val argsPreview: JsonElement? = null,
    ) : AssistantEvent {
        override val eventName: String get() = "tool_invoked"
    }

    @Serializable
    data class ToolCompleted(
        @SerialName("tool") val tool: String,
        @SerialName("resultSummary") val resultSummary: String,
        @SerialName("durationMs") val durationMs: Long,
    ) : AssistantEvent {
        override val eventName: String get() = "tool_completed"
    }

    @Serializable
    data class MapUpdate(
        @SerialName("action") val action: String,
        @SerialName("layer") val layer: String,
        @SerialName("mode") val mode: String,
        @SerialName("markers") val markers: List<MarkerPayload> = emptyList(),
        @SerialName("focus") val focus: FocusPayload? = null,
        @SerialName("highlightId") val highlightId: String? = null,
    ) : AssistantEvent {
        override val eventName: String get() = "map_update"
    }

    @Serializable
    data class TextBlock(
        @SerialName("blockId") val blockId: String,
        @SerialName("delta") val delta: String,
        @SerialName("done") val done: Boolean = false,
    ) : AssistantEvent {
        override val eventName: String get() = "text_block"
    }

    @Serializable
    data class CardBlock(
        @SerialName("cardType") val cardType: String,
        @SerialName("data") val data: JsonElement,
    ) : AssistantEvent {
        override val eventName: String get() = "card_block"
    }

    @Serializable
    data class ProfileUpdated(
        @SerialName("fieldsChanged") val fieldsChanged: List<String>,
    ) : AssistantEvent {
        override val eventName: String get() = "profile_updated"
    }

    @Serializable
    data class ErrorEvent(
        @SerialName("reason") val reason: String,
        @SerialName("recoverable") val recoverable: Boolean,
        @SerialName("retryInMs") val retryInMs: Long? = null,
    ) : AssistantEvent {
        override val eventName: String get() = "error"
    }

    @Serializable
    data class TurnCompleted(
        @SerialName("turnId") val turnId: String,
        @SerialName("latencyTotalMs") val latencyTotalMs: Long,
        @SerialName("toolsUsed") val toolsUsed: Int,
        @SerialName("costEstimateUsd") val costEstimateUsd: Double? = null,
    ) : AssistantEvent {
        override val eventName: String get() = "turn_completed"
    }

    @Serializable
    data class DialogConfig(
        @SerialName("dialog") val dialog: RemoteDialog,
    ) : AssistantEvent {
        override val eventName: String get() = "dialog_config"
    }
}

@Serializable
data class MarkerPayload(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("photoUrl") val photoUrl: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("ratingCount") val ratingCount: Int? = null,
    @SerialName("placeType") val placeType: String? = null,
    @SerialName("address") val address: String? = null,
    /**
     * Canonical PlaceCategory enum name (e.g. "RESTAURANT", "COFFEE",
     * "HOTEL"). Server-resolved via PlaceCategoryResolver; client uses
     * it to pick a Material icon for the marker. Optional — older
     * server builds didn't send it, and the client falls back to
     * PlaceCategory.fromLabel(placeType) in the mapper.
     */
    @SerialName("category") val category: String? = null,
    /**
     * `true` if this marker is the anchor of a "near X" query — the
     * place the user is pivoting around (e.g. "AVM'ye yakın otoparklar"
     * → AVM is the anchor, parkings are the neighbours). Client draws
     * the anchor with a distinct (accent / larger) glyph.
     */
    @SerialName("isAnchor") val isAnchor: Boolean = false,
    @SerialName("rationale") val rationale: String? = null,
    @SerialName("area") val area: String? = null,
)

@Serializable
data class FocusPayload(
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("zoom") val zoom: Int? = null,
    @SerialName("bbox") val bbox: BoundingBox? = null,
)

@Serializable
data class BoundingBox(
    @SerialName("minLat") val minLat: Double,
    @SerialName("minLng") val minLng: Double,
    @SerialName("maxLat") val maxLat: Double,
    @SerialName("maxLng") val maxLng: Double,
)
