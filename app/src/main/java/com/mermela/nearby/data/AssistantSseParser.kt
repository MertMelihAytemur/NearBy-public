package com.mermela.nearby.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import timber.log.Timber

/**
 * SSE parser for the `/v2/assistant/chat` endpoint. Pattern mirrors
 * `ScoutSseParser` — each event is `event: <name>` + `data: {json}` + blank
 * line. The dispatch table here maps the wire name to the matching
 * [AssistantEvent] subclass and decodes the payload with its serializer.
 *
 * Unknown event names are logged and skipped so the server can introduce
 * new events without breaking older clients.
 */
internal fun ResponseBody.parseAssistantSse(json: Json): Flow<AssistantEvent> = flow {
    use { body ->
        val reader = body.byteStream().bufferedReader()
        var eventName: String? = null
        val dataBuf = StringBuilder()

        fun reset() {
            eventName = null
            dataBuf.clear()
        }

        suspend fun dispatch(emit: suspend (AssistantEvent) -> Unit) {
            val name = eventName ?: return
            val payload = dataBuf.toString()
            val parsed: AssistantEvent? = try {
                when (name) {
                    "turn_started"    -> json.decodeFromString(AssistantEvent.TurnStarted.serializer(), payload)
                    "thinking"        -> json.decodeFromString(AssistantEvent.Thinking.serializer(), payload)
                    "tool_invoked"    -> json.decodeFromString(AssistantEvent.ToolInvoked.serializer(), payload)
                    "tool_completed"  -> json.decodeFromString(AssistantEvent.ToolCompleted.serializer(), payload)
                    "map_update"      -> json.decodeFromString(AssistantEvent.MapUpdate.serializer(), payload)
                    "text_block"      -> json.decodeFromString(AssistantEvent.TextBlock.serializer(), payload)
                    "card_block"      -> json.decodeFromString(AssistantEvent.CardBlock.serializer(), payload)
                    "profile_updated" -> json.decodeFromString(AssistantEvent.ProfileUpdated.serializer(), payload)
                    "error"           -> json.decodeFromString(AssistantEvent.ErrorEvent.serializer(), payload)
                    "turn_completed"  -> json.decodeFromString(AssistantEvent.TurnCompleted.serializer(), payload)
                    "dialog_config"   -> json.decodeFromString(AssistantEvent.DialogConfig.serializer(), payload)
                    else -> {
                        Timber.w("Assistant SSE: skipping unknown event '%s'", name)
                        null
                    }
                }
            } catch (t: Throwable) {
                Timber.e(t, "Assistant SSE: failed to decode '%s' payload", name)
                null
            }
            parsed?.let { emit(it) }
        }

        while (true) {
            val line = reader.readLine() ?: break
            when {
                line.isEmpty() -> {
                    dispatch { emit(it) }
                    reset()
                }
                line.startsWith(":") -> { /* SSE comment / keep-alive */ }
                line.startsWith("event:") -> eventName = line.substringAfter("event:").trim()
                line.startsWith("data:") -> {
                    if (dataBuf.isNotEmpty()) dataBuf.append('\n')
                    dataBuf.append(line.substringAfter("data:").trimStart())
                }
            }
        }
        // Flush a tail event if the server ended the stream without a final blank line.
        dispatch { emit(it) }
    }
}.flowOn(Dispatchers.IO)
