package com.mermela.nearby.domain

/**
 * Single-screen state holder for the assistant surface. Owned by the
 * AssistantViewModel (commit 4) and exposed as a `StateFlow` so the
 * UI can react to changes.
 *
 * Three orthogonal collections so each can update independently without
 * triggering recomposition of unrelated parts:
 *   - [messages] grow append-only (chat history)
 *   - [markers] are replaced by layer (server's mode=replace|add|fade)
 *   - [activeTool] / [planOverlay] are transient UI state
 */
data class ConversationState(
    val conversationId: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val markers: List<MarkerState> = emptyList(),
    val activeTool: ActiveToolStatus? = null,
    val activitySteps: List<ToolActivity> = emptyList(),
    val planOverlay: PlanOverlayRequest? = null,
    val savedFilterEnabled: Boolean = false,
    val isStreaming: Boolean = false,
    val lastError: String? = null,
)

/** "Yer arıyorum…" ghost chip above the input bar. */
data class ActiveToolStatus(
    val tool: String,
    val status: String,
)

/** One step in the live activity trace shown while a turn is streaming. */
data class ToolActivity(
    val tool: String,
    val label: String,
    val done: Boolean = false,
)

/** Server emitted a day_plan or trip_plan card; UI should open the modal. */
data class PlanOverlayRequest(
    val cardType: String,        // "day_plan" | "trip_plan"
    val rawJson: String,
)

/**
 * Update message a repository emits into the UI. Maps 1:1 from the
 * wire-level events but in the shape the UI actually needs.
 */
sealed interface AssistantTurnUpdate {
    data class TurnStarted(val turnId: String, val conversationId: String) : AssistantTurnUpdate
    data class Thinking(val status: String) : AssistantTurnUpdate
    data class ToolStarted(val tool: String, val statusText: String) : AssistantTurnUpdate
    data class ToolFinished(val tool: String) : AssistantTurnUpdate
    data class TextDelta(val blockId: String, val delta: String, val done: Boolean) : AssistantTurnUpdate
    data class MarkersChanged(val markers: List<MarkerState>, val mode: String, val layer: String) : AssistantTurnUpdate
    data class CardArrived(val cardType: String, val rawJson: String) : AssistantTurnUpdate
    data class QuickActionsArrived(val items: List<QuickActionItem>) : AssistantTurnUpdate
    data class ProfileChanged(val fields: List<String>) : AssistantTurnUpdate
    data class TurnFinished(val turnId: String, val latencyMs: Long, val toolsUsed: Int) : AssistantTurnUpdate
    data class Failed(val reason: String, val recoverable: Boolean) : AssistantTurnUpdate
}
