package com.mermela.nearby.data

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Posts to `/v2/assistant/chat` and streams the SSE response as a Flow of
 * [AssistantEvent]s via [parseAssistantSse]. Network failures are surfaced
 * as a synthetic non-recoverable [AssistantEvent.ErrorEvent] so the UI has
 * a single error channel to react to.
 */
@Singleton
class AssistantSseClientImpl @Inject constructor(
    private val api: NearbyApiService,
    private val crashReporter: CrashReporter,
    private val json: Json,
) : AssistantSseClient {

    override suspend fun chat(request: AssistantChatRequest): Flow<AssistantEvent> = flow {
        val body = api.chatAssistant(request)
        body.parseAssistantSse(json).collect { emit(it) }
    }
        .catch { t ->
            crashReporter.recordHandledException(t, "AssistantSseClientImpl.chat")
            emit(
                AssistantEvent.ErrorEvent(
                    reason = t.message ?: "stream_failed",
                    recoverable = false,
                )
            )
        }
        .flowOn(Dispatchers.IO)

    override suspend fun submitTripIntent(
        request: TripIntentSubmitRequest,
    ): Flow<AssistantEvent> = flow {
        val body = api.submitTripIntent(request)
        body.parseAssistantSse(json).collect { emit(it) }
    }
        .catch { t ->
            crashReporter.recordHandledException(t, "AssistantSseClientImpl.submitTripIntent")
            emit(
                AssistantEvent.ErrorEvent(
                    reason = t.message ?: "stream_failed",
                    recoverable = false,
                )
            )
        }
        .flowOn(Dispatchers.IO)
}
