package com.mermela.nearby.domain

import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import java.util.UUID

/**
 * Pure reducer that folds an [AssistantTurnUpdate] into the running
 * [ConversationState]. Lives separate from the ViewModel so it can be
 * unit-tested against a list of updates without Hilt/Android plumbing.
 *
 * Append-only for messages; markers are partitioned by `layer` so a
 * `map_update` replaces only its own layer. Cards split into inline
 * (clarify) vs overlay (day_plan, trip_plan) per design lock §3 row 7.
 */
internal fun ConversationState.applyTurnUpdate(update: AssistantTurnUpdate): ConversationState =
    when (update) {
        is AssistantTurnUpdate.TurnStarted -> copy(
            conversationId = update.conversationId,
            isStreaming = true,
            lastError = null,
            activitySteps = emptyList(),
        )

        is AssistantTurnUpdate.Thinking -> copy(
            activeTool = ActiveToolStatus(tool = THINKING_PSEUDO_TOOL, status = update.status),
        )

        is AssistantTurnUpdate.ToolStarted -> {
            val existingIdx = activitySteps.indexOfLast { it.tool == update.tool }
            val dedupedSteps = if (existingIdx >= 0) {
                activitySteps.toMutableList().also {
                    it[existingIdx] = it[existingIdx].copy(label = update.statusText, done = false)
                }
            } else {
                activitySteps + ToolActivity(
                    tool = update.tool,
                    label = update.statusText,
                    done = false,
                )
            }
            val withStatus = copy(
                activeTool = ActiveToolStatus(tool = update.tool, status = update.statusText),
                activitySteps = dedupedSteps.map { it.copy(done = it.tool != update.tool) },
            )
            val tripSkeletonInFlight = messages.any {
                it is ChatMessage.Card && it.cardType == TRIP_PLAN_SKELETON
            }
            when {
                update.tool == "search_places" &&
                    !tripSkeletonInFlight &&
                    messages.none { it is ChatMessage.MarkerGroup && it.streaming } -> withStatus.copy(
                    messages = withStatus.messages + ChatMessage.MarkerGroup(
                        id = "stream-${UUID.randomUUID()}",
                        markers = emptyList(),
                        layer = "discovery.streamed",
                        streaming = true,
                        targetTotal = SHIMMER_PLACEHOLDER_COUNT,
                    ),
                )
                update.tool == "plan_trip" &&
                    messages.none { it is ChatMessage.Card && it.cardType == TRIP_PLAN_SKELETON } -> withStatus.copy(
                    messages = withStatus.messages + ChatMessage.Card(
                        id = "skeleton-${UUID.randomUUID()}",
                        cardType = TRIP_PLAN_SKELETON,
                        rawJson = buildTripSkeletonJson(messages),
                    ),
                )
                else -> withStatus
            }
        }

        is AssistantTurnUpdate.ToolFinished -> {
            // Row done-state is driven by next ToolStarted / TurnFinished, not by finish (avoids same-tool flicker).
            val nextActive = if (activeTool?.tool == update.tool) null else activeTool
            copy(activeTool = nextActive)
        }

        is AssistantTurnUpdate.TextDelta -> {
            val existingIdx = messages.indexOfLast {
                it is ChatMessage.AssistantText && it.id == update.blockId
            }
            val nextMessages = if (existingIdx >= 0) {
                val current = messages[existingIdx] as ChatMessage.AssistantText
                messages.toMutableList().also {
                    it[existingIdx] = current.copy(
                        text = current.text + update.delta,
                        streaming = !update.done,
                    )
                }
            } else {
                // Custom cards (transit / flights / hotels / travel_guide)
                // arrive DURING tool execution, before the turn's framing text.
                // The model says "kart aşağıda", so the text must sit ABOVE
                // them — insert the new text block before any trailing Card
                // messages instead of appending at the very end.
                var insertAt = messages.size
                while (insertAt > 0 && messages[insertAt - 1] is ChatMessage.Card) insertAt--
                messages.toMutableList().also {
                    it.add(
                        insertAt,
                        ChatMessage.AssistantText(
                            id = update.blockId,
                            text = update.delta,
                            streaming = !update.done,
                        ),
                    )
                }
            }
            copy(messages = nextMessages, activeTool = null)
        }

        is AssistantTurnUpdate.MarkersChanged -> {
            val sameLayerIds = markers.filter { it.layer == update.layer }.map { it.placeId }.toSet()
            val newMarkers = update.markers.filter { it.placeId !in sameLayerIds }
            val nextMarkers = markers + newMarkers

            val nextMessages = if (update.markers.isEmpty()) {
                messages
            } else {
                // Pending shimmer group (created by ToolStarted for an
                // initial search OR by requestMoreMarkers for load-more)
                // is the canonical landing slot for the map_update.
                // Fill its markers and drop shimmer flags; ignore mode.
                val pendingIdx = messages.indexOfLast {
                    it is ChatMessage.MarkerGroup && it.streaming
                }
                if (pendingIdx >= 0) {
                    val grp = messages[pendingIdx] as ChatMessage.MarkerGroup
                    messages.toMutableList().also {
                        it[pendingIdx] = grp.copy(
                            markers = grp.markers + update.markers,
                            layer = update.layer,
                            streaming = false,
                            targetTotal = null,
                            loadingMore = false,
                        )
                    }
                } else when (update.mode) {
                    "add" -> {
                        // Legacy pagination path without shimmer — extend
                        // the latest same-layer group if any.
                        val lastIdx = messages.indexOfLast {
                            it is ChatMessage.MarkerGroup && it.layer == update.layer
                        }
                        if (lastIdx >= 0) {
                            val grp = messages[lastIdx] as ChatMessage.MarkerGroup
                            messages.toMutableList().also {
                                it[lastIdx] = grp.copy(
                                    markers = grp.markers + update.markers,
                                    loadingMore = false,
                                )
                            }
                        } else {
                            messages + ChatMessage.MarkerGroup(
                                id = "markers-${update.layer}-${UUID.randomUUID()}",
                                markers = update.markers,
                                layer = update.layer,
                            )
                        }
                    }
                    else -> {
                        // notification_tap or any other "replace" without a
                        // pending shimmer group. Drop the layer's existing
                        // group (if any) and append fresh.
                        messages.filterNot {
                            it is ChatMessage.MarkerGroup && it.layer == update.layer
                        } + ChatMessage.MarkerGroup(
                            id = "markers-${update.layer}-${UUID.randomUUID()}",
                            markers = update.markers,
                            layer = update.layer,
                        )
                    }
                }
            }
            copy(markers = nextMarkers, messages = nextMessages)
        }

        is AssistantTurnUpdate.CardArrived -> when (update.cardType) {
            "trip_plan" -> copy(
                messages = messages
                    .filterNot { it is ChatMessage.Card && it.cardType == TRIP_PLAN_SKELETON } +
                    ChatMessage.Card(
                        id = UUID.randomUUID().toString(),
                        cardType = update.cardType,
                        rawJson = update.rawJson,
                    ),
            )
            else -> copy(
                messages = messages + ChatMessage.Card(
                    id = UUID.randomUUID().toString(),
                    cardType = update.cardType,
                    rawJson = update.rawJson,
                    deferred = isStreaming && update.cardType in DEFERRED_CARD_TYPES,
                ),
            )
        }

        // Quick actions live in a separate VM StateFlow so the chat-input
        // strip can update without forcing a ConversationState recomposition.
        is AssistantTurnUpdate.QuickActionsArrived -> this

        // Profile changes are observed by settings/profile surfaces, not by the
        // chat surface itself. Logging/refresh hook lands when those surfaces do.
        is AssistantTurnUpdate.ProfileChanged -> this

        is AssistantTurnUpdate.TurnFinished -> {
            // Defensive: any AssistantText still flagged streaming OR
            // MarkerGroup still flagged shimmer/loading gets closed out,
            // in case the server crashed mid-turn and never fired the
            // map_update that would have settled the shimmer. Any
            // leftover trip_plan_skeleton (plan_trip failed without
            // emitting the real card) is also dropped.
            val pruned = messages.filterNot { it is ChatMessage.Card && it.cardType == TRIP_PLAN_SKELETON }
            val closed = pruned.map { msg ->
                when (msg) {
                    is ChatMessage.AssistantText ->
                        if (msg.streaming) msg.copy(streaming = false) else msg
                    is ChatMessage.MarkerGroup ->
                        if (msg.streaming || msg.targetTotal != null || msg.loadingMore) {
                            msg.copy(streaming = false, targetTotal = null, loadingMore = false)
                        } else msg
                    is ChatMessage.Card ->
                        if (msg.deferred) msg.copy(deferred = false) else msg
                    else -> msg
                }
            }
            copy(
                messages = closed,
                isStreaming = false,
                activeTool = null,
                activitySteps = activitySteps.map { it.copy(done = true) },
            )
        }

        is AssistantTurnUpdate.Failed -> copy(
            lastError = update.reason,
            isStreaming = false,
            activeTool = null,
        )
    }

/** Sentinel tool name used when the server sends a generic `thinking` event. */
internal const val THINKING_PSEUDO_TOOL = "_thinking"

/** Optimistic shimmer slot count shown when search_places starts. */
internal const val SHIMMER_PLACEHOLDER_COUNT = 3

internal const val TRIP_PLAN_SKELETON = "trip_plan_skeleton"

// Interactive form cards held hidden until the turn's activity trace finishes.
private val DEFERRED_CARD_TYPES = setOf("flight_form", "trip_form", "clarify")

private val GEZI_PLANLA_DESTINATION = Regex("""Gezi planla:\s*([^,]+?)\s*,""", RegexOption.IGNORE_CASE)
private val GEZI_PLANLA_DAYS = Regex("""(\d{1,2})\s*g[üu]n""", RegexOption.IGNORE_CASE)

internal fun buildTripSkeletonJson(messages: List<ChatMessage>): String {
    val lastUser = messages.lastOrNull { it is ChatMessage.User } as? ChatMessage.User
    val text = lastUser?.text.orEmpty()
    val destination = GEZI_PLANLA_DESTINATION.find(text)?.groupValues?.get(1)?.trim().orEmpty()
    val totalDays = GEZI_PLANLA_DAYS.find(text)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 14) ?: 3
    val safeDest = destination.replace("\"", "\\\"")
    return """{"destination":"$safeDest","totalDays":$totalDays}"""
}

/** Skeleton payload built directly from the wizard request — no regex over user text. */
fun buildTripIntentSkeletonJson(
    req: TripIntentSubmitRequest,
): String {
    val days = (req.durationDays ?: 3).coerceIn(1, 14)
    val safeDest = req.destination.replace("\"", "\\\"")
    return """{"destination":"$safeDest","totalDays":$days}"""
}
