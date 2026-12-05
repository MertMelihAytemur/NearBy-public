package com.mermela.nearby.data

import com.mermela.nearby.data.trips.TripIntentCancelRequest
import com.mermela.nearby.data.trips.TripIntentCancelResponse
import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import com.mermela.nearby.domain.AssistantTurnUpdate
import kotlinx.coroutines.flow.Flow

/**
 * Domain-facing facade around the SSE client. Translates wire events
 * into [AssistantTurnUpdate]s the UI layer consumes, and owns
 * conversation persistence (load prior history on app open).
 *
 * Stub for commit 1 — wired in commit 4.
 */
interface AssistantRepository {
    /** Loads the current conversation's prior history, if any. */
    suspend fun loadCurrentConversation(): List<AssistantTurnUpdate>

    /** Sends a user message and streams the turn's events as domain updates. */
    suspend fun sendMessage(request: AssistantChatRequest): Flow<AssistantTurnUpdate>

    /**
     * Submits a structured trip intent (from the wizard sheet) and streams
     * the resulting plan_trip turn's events as domain updates — same shape
     * as [sendMessage] so the chat surface can render it the usual way.
     */
    suspend fun submitTripIntent(
        request: TripIntentSubmitRequest,
    ): Flow<AssistantTurnUpdate>

    /**
     * Tells the server the user cancelled the wizard. Server appends a
     * short assistant note to the conversation so silence is avoided.
     */
    suspend fun cancelTripIntent(
        request: TripIntentCancelRequest,
    ): Result<TripIntentCancelResponse>
}
