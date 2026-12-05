package com.mermela.nearby.data

import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import kotlinx.coroutines.flow.Flow

/**
 * SSE consumer for `POST /v2/assistant/chat`. Streams [AssistantEvent]s
 * as the server emits them.
 *
 * Stub for commit 1 — real implementation lands in commit 3 alongside
 * the SSE parser. Pattern reused from `ScoutSseParser`.
 */
interface AssistantSseClient {
    suspend fun chat(request: AssistantChatRequest): Flow<AssistantEvent>
    suspend fun submitTripIntent(
        request: TripIntentSubmitRequest,
    ): Flow<AssistantEvent>
}
