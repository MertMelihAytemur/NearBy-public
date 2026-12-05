package com.mermela.nearby.data.remote.sse

import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatBlock
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import timber.log.Timber

/**
 * Minimal SSE parser for the `/v1/scout/chat` endpoint.
 *
 * The event stream the server emits is restricted to four named events
 * (thinking_started, block, completed, error). Each event is a `event:` line
 * followed by a single `data:` JSON line and a blank-line terminator, e.g.:
 *
 *   event: block
 *   data: {"type":"text","text":"..."}
 *
 * The parser yields one raw [ScoutSseEvent] per terminator and lets the caller
 * map them into the public domain stream events. Unknown event names are
 * logged and skipped — we tolerate the server adding new event types without
 * breaking the consumer.
 */
internal sealed interface ScoutSseEvent {
    data object Thinking : ScoutSseEvent
    data class Block(val block: RemoteScoutChatBlock) : ScoutSseEvent
    data class Completed(
        val conversationId: String,
        val chatBox: RemoteScoutChatBox,
        val relatedQuestions: List<String>,
    ) : ScoutSseEvent
    data class Failed(val code: String, val userMessage: String) : ScoutSseEvent
}

@Serializable
private data class CompletedPayload(
    @SerialName("conversationId") val conversationId: String,
    @SerialName("chatBox") val chatBox: RemoteScoutChatBox,
    @SerialName("relatedQuestions") val relatedQuestions: List<String> = emptyList(),
)

@Serializable
private data class ErrorPayload(
    @SerialName("code") val code: String,
    @SerialName("userMessage") val userMessage: String,
)

/**
 * Streams parsed events as the server emits them. The returned flow runs on
 * [Dispatchers.IO] (the underlying stream is blocking) and closes the
 * [ResponseBody] when the flow terminates for any reason.
 */
internal fun ResponseBody.parseScoutSse(json: Json): Flow<ScoutSseEvent> = flow {
    use { body ->
        val reader = body.byteStream().bufferedReader()
        var eventName: String? = null
        val dataBuf = StringBuilder()

        fun reset() {
            eventName = null
            dataBuf.clear()
        }

        suspend fun dispatch(emit: suspend (ScoutSseEvent) -> Unit) {
            val name = eventName ?: return
            val payload = dataBuf.toString()
            val parsed = try {
                when (name) {
                    "thinking_started" -> ScoutSseEvent.Thinking
                    "block" -> ScoutSseEvent.Block(json.decodeFromString(RemoteScoutChatBlock.serializer(), payload))
                    "completed" -> {
                        val c = json.decodeFromString(CompletedPayload.serializer(), payload)
                        ScoutSseEvent.Completed(c.conversationId, c.chatBox, c.relatedQuestions)
                    }
                    "error" -> {
                        val e = json.decodeFromString(ErrorPayload.serializer(), payload)
                        ScoutSseEvent.Failed(e.code, e.userMessage)
                    }
                    else -> {
                        Timber.w("Scout SSE: skipping unknown event '%s'", name)
                        null
                    }
                }
            } catch (t: Throwable) {
                Timber.e(t, "Scout SSE: failed to decode '%s' payload", name)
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
