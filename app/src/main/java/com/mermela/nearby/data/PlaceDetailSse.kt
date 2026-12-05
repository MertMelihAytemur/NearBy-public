package com.mermela.nearby.data

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.remote.api.NearbyApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

// ===== Wire DTOs (match the server's SSE `detail` payload) =====

@Serializable
data class PlaceDetailBundleDto(
    val cached: Boolean = false,
    val facts: PlaceFactsDto? = null,
    val photos: List<String> = emptyList(),
    val reviews: List<PlaceReviewDto> = emptyList(),
    val sources: List<PlaceSourceDto> = emptyList(),
)

@Serializable
data class PlaceFactsDto(
    val title: String? = null,
    val rating: Double? = null,
    val reviewsCount: Int? = null,
    val price: String? = null,
    val type: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val website: String? = null,
    val openState: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val hours: List<Map<String, String>> = emptyList(),
)

@Serializable
data class PlaceReviewDto(
    val snippet: String? = null,
    val rating: Double? = null,
    val source: String? = null,
    val link: String? = null,
    val date: String? = null,
)

@Serializable
data class PlaceSourceDto(
    val label: String? = null,
    val url: String? = null,
)

@Serializable
data class PlaceAnalysisDto(
    val scores: List<PlaceScoreDto> = emptyList(),
    val tags: List<String> = emptyList(),
)

@Serializable
data class PlaceScoreDto(
    val label: String = "",
    val score: Double = 0.0,
)

@Serializable
private data class NarrativeDeltaDto(@SerialName("text") val text: String = "")

@Serializable
private data class DoneDto(@SerialName("cached") val cached: Boolean = false)

@Serializable
private data class DetailErrorDto(@SerialName("message") val message: String = "error")

// ===== Stream events =====

sealed interface PlaceDetailEvent {
    data class Bundle(val bundle: PlaceDetailBundleDto) : PlaceDetailEvent
    data class NarrativeDelta(val text: String) : PlaceDetailEvent
    data class Analysis(val analysis: PlaceAnalysisDto) : PlaceDetailEvent
    data class Done(val cached: Boolean) : PlaceDetailEvent
    data class Error(val message: String) : PlaceDetailEvent
}

/**
 * SSE parser for `/v2/places/{id}/detail`. Mirrors [parseAssistantSse]:
 * `event: <name>` + `data: {json}` + blank line. Unknown events skipped.
 */
internal fun ResponseBody.parsePlaceDetailSse(json: Json): Flow<PlaceDetailEvent> = flow {
    use { body ->
        val reader = body.byteStream().bufferedReader()
        var eventName: String? = null
        val dataBuf = StringBuilder()

        fun reset() {
            eventName = null
            dataBuf.clear()
        }

        suspend fun dispatch(emit: suspend (PlaceDetailEvent) -> Unit) {
            val name = eventName ?: return
            val payload = dataBuf.toString()
            val parsed: PlaceDetailEvent? = try {
                when (name) {
                    "detail" -> PlaceDetailEvent.Bundle(json.decodeFromString(PlaceDetailBundleDto.serializer(), payload))
                    "narrative" -> PlaceDetailEvent.NarrativeDelta(json.decodeFromString(NarrativeDeltaDto.serializer(), payload).text)
                    "analysis" -> PlaceDetailEvent.Analysis(json.decodeFromString(PlaceAnalysisDto.serializer(), payload))
                    "done" -> PlaceDetailEvent.Done(json.decodeFromString(DoneDto.serializer(), payload).cached)
                    "error" -> PlaceDetailEvent.Error(json.decodeFromString(DetailErrorDto.serializer(), payload).message)
                    else -> {
                        Timber.w("PlaceDetail SSE: skipping unknown event '%s'", name)
                        null
                    }
                }
            } catch (t: Throwable) {
                Timber.e(t, "PlaceDetail SSE: failed to decode '%s'", name)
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
                line.startsWith(":") -> { /* keep-alive */ }
                line.startsWith("event:") -> eventName = line.substringAfter("event:").trim()
                line.startsWith("data:") -> {
                    if (dataBuf.isNotEmpty()) dataBuf.append('\n')
                    dataBuf.append(line.substringAfter("data:").trimStart())
                }
            }
        }
        dispatch { emit(it) }
    }
}.flowOn(Dispatchers.IO)

/**
 * Streams the v2 editorial place detail. Network failures surface as a
 * single [PlaceDetailEvent.Error] so the sheet has one error channel.
 */
@Singleton
class PlaceDetailRepository @Inject constructor(
    private val api: NearbyApiService,
    private val crashReporter: CrashReporter,
    private val json: Json,
) {
    fun stream(placeId: String, refresh: Boolean = false): Flow<PlaceDetailEvent> = flow {
        val body = api.placeDetail(placeId = placeId, refresh = refresh)
        body.parsePlaceDetailSse(json).collect { emit(it) }
    }.catch { t ->
        crashReporter.recordHandledException(t, "PlaceDetailRepository.stream")
        emit(PlaceDetailEvent.Error(t.message ?: "stream_failed"))
    }.flowOn(Dispatchers.IO)
}
