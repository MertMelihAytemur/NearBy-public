package com.mermela.nearby.core.analytics

import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.AnalyticsEventRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServerAnalyticsSink @Inject constructor(
    private val apiService: NearbyApiService
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun logEvent(event: AnalyticsEvent) {
        if (!SERVER_ANALYTICS_ENABLED || !event.sendToServer) return

        val request = event.toServerRequest()
        scope.launch {
            runCatching {
                apiService.trackAnalyticsEvent(request)
            }.onFailure { throwable ->
                Timber.w(throwable, "Failed to send analytics event to Nearby backend: ${event.name}")
            }
        }
    }

    private fun AnalyticsEvent.toServerRequest(): AnalyticsEventRequest {
        val enrichedParameters = parameters.toMutableMap().apply {
            putIfAbsent(AnalyticsParams.APP_LANGUAGE, Locale.getDefault().language)
            putIfAbsent(AnalyticsParams.COUNTRY, Locale.getDefault().country)
        }

        return AnalyticsEventRequest(
            name = name,
            occurredAt = System.currentTimeMillis(),
            parameters = enrichedParameters.mapValues { (_, value) -> value?.toString().orEmpty().take(250) }
        )
    }

    private companion object {
        const val SERVER_ANALYTICS_ENABLED = true
    }
}
