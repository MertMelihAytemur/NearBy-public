package com.mermela.nearby.data

import com.mermela.nearby.core.dialog.AppDialogConfigHandler
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.trips.TripIntentCancelRequest
import com.mermela.nearby.data.trips.TripIntentCancelResponse
import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import com.mermela.nearby.domain.AssistantTurnUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Default [AssistantRepository] — the only thing the ViewModel layer
 * sees from this package. Hides the wire-event sealed type and the
 * SSE plumbing behind a Flow of [AssistantTurnUpdate].
 *
 * `loadCurrentConversation()` is intentionally empty for now. The server
 * persists history (V25 tables, ExposedAssistantConversationRepository)
 * but does not yet expose a GET endpoint for replay. Once the server
 * adds `GET /v2/assistant/conversations/{id}/messages` this can hydrate
 * the chat sheet on app open.
 */
@Singleton
class AssistantRepositoryImpl @Inject constructor(
    private val sseClient: AssistantSseClient,
    private val api: NearbyApiService,
    private val json: Json,
    private val dialogHandler: AppDialogConfigHandler,
) : AssistantRepository {

    override suspend fun loadCurrentConversation(): List<AssistantTurnUpdate> = emptyList()

    override suspend fun sendMessage(request: AssistantChatRequest): Flow<AssistantTurnUpdate> = flow {
        sseClient.chat(request).collect { event ->
            if (event is AssistantEvent.DialogConfig) {
                dialogHandler.enqueue(event.dialog)
                return@collect
            }
            event.toTurnUpdate(json)?.let { emit(it) }
        }
    }

    override suspend fun submitTripIntent(
        request: TripIntentSubmitRequest,
    ): Flow<AssistantTurnUpdate> = flow {
        sseClient.submitTripIntent(request).collect { event ->
            if (event is AssistantEvent.DialogConfig) {
                dialogHandler.enqueue(event.dialog)
                return@collect
            }
            event.toTurnUpdate(json)?.let { emit(it) }
        }
    }

    override suspend fun cancelTripIntent(
        request: TripIntentCancelRequest,
    ): Result<TripIntentCancelResponse> = runCatching {
        api.cancelTripIntent(request)
    }
}
