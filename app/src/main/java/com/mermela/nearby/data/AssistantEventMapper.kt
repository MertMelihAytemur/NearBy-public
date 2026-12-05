package com.mermela.nearby.data

import com.mermela.nearby.domain.AssistantTurnUpdate
import com.mermela.nearby.domain.MarkerState
import com.mermela.nearby.domain.QuickActionItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray

/**
 * Wire → domain translation for the single SSE turn. The repository owns
 * the pipeline; this file is a pure mapper so it can be unit-tested in
 * isolation and so the [AssistantTurnUpdate] surface stays the single
 * thing the ViewModel layer sees.
 *
 * Not every wire event has a UI consequence today — some are pass-through
 * (TurnStarted) and some collapse into a single domain action with
 * different intent (ToolInvoked/Thinking both indicate "show progress").
 */
internal fun AssistantEvent.toTurnUpdate(json: Json): AssistantTurnUpdate? = when (this) {
    is AssistantEvent.TurnStarted -> AssistantTurnUpdate.TurnStarted(
        turnId = turnId,
        conversationId = conversationId,
    )

    is AssistantEvent.Thinking -> AssistantTurnUpdate.Thinking(status = status)

    is AssistantEvent.ToolInvoked -> AssistantTurnUpdate.ToolStarted(
        tool = tool,
        statusText = status,
    )

    is AssistantEvent.ToolCompleted -> AssistantTurnUpdate.ToolFinished(tool = tool)

    is AssistantEvent.MapUpdate -> {
        val anchor = markers.firstOrNull { it.isAnchor }
        AssistantTurnUpdate.MarkersChanged(
            markers = markers.map {
                it.toState(
                    layer = layer,
                    highlightId = highlightId,
                    anchorLat = anchor?.latitude?.takeIf { _ -> !it.isAnchor },
                    anchorLng = anchor?.longitude?.takeIf { _ -> !it.isAnchor },
                    anchorName = anchor?.name?.takeIf { _ -> !it.isAnchor },
                )
            },
            mode = mode,
            layer = layer,
        )
    }

    is AssistantEvent.TextBlock -> AssistantTurnUpdate.TextDelta(
        blockId = blockId,
        delta = delta,
        done = done,
    )

    is AssistantEvent.CardBlock -> if (cardType == "quick_actions") {
        AssistantTurnUpdate.QuickActionsArrived(items = parseQuickActions(data))
    } else {
        AssistantTurnUpdate.CardArrived(
            cardType = cardType,
            // Re-serialize the JsonElement so the UI layer can defer parsing to
            // the matching card composable without depending on kotlinx-serialization
            // JsonElement directly. String form keeps the ViewModel/state holder
            // serializable too (useful for SavedStateHandle later).
            rawJson = json.encodeToString(JsonElement.serializer(), data),
        )
    }

    is AssistantEvent.ProfileUpdated -> AssistantTurnUpdate.ProfileChanged(fields = fieldsChanged)

    is AssistantEvent.ErrorEvent -> AssistantTurnUpdate.Failed(
        reason = reason,
        recoverable = recoverable,
    )

    is AssistantEvent.TurnCompleted -> AssistantTurnUpdate.TurnFinished(
        turnId = turnId,
        latencyMs = latencyTotalMs,
        toolsUsed = toolsUsed,
    )

    is AssistantEvent.DialogConfig -> null
}

private fun parseQuickActions(data: JsonElement): List<QuickActionItem> {
    val obj = data as? JsonObject ?: return emptyList()
    val arr = obj["items"]?.jsonArray ?: return emptyList()
    return arr.mapNotNull { el ->
        val item = el as? JsonObject ?: return@mapNotNull null
        val label = (item["label"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val prompt = (item["prompt"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val icon = (item["icon"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        QuickActionItem(label = label, prompt = prompt, icon = icon)
    }.take(4)
}

private fun MarkerPayload.toState(
    layer: String,
    highlightId: String?,
    anchorLat: Double? = null,
    anchorLng: Double? = null,
    anchorName: String? = null,
    rationaleOverride: String? = null,
    rationale: String? = null,
): MarkerState =
    MarkerState(
        placeId = placeId,
        name = name,
        latitude = latitude,
        longitude = longitude,
        photoUrl = photoUrl,
        rating = rating,
        ratingCount = ratingCount,
        placeType = placeType,
        address = address,
        layer = layer,
        highlighted = (highlightId != null && highlightId == placeId),
        category = category,
        isAnchor = isAnchor,
        anchorLat = anchorLat,
        anchorLng = anchorLng,
        anchorName = anchorName,
        rationale = rationaleOverride ?: this.rationale,
        area = area,
    )
