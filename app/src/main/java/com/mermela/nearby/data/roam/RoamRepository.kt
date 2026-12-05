package com.mermela.nearby.data.roam

import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.RoamConsentDto
import com.mermela.nearby.data.remote.dto.nearby.RoamConsentRequest
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import com.mermela.nearby.data.remote.dto.nearby.RoamPingBatchRequest
import com.mermela.nearby.data.remote.dto.nearby.RoamPingBatchResponse
import com.mermela.nearby.data.remote.dto.nearby.RoamPingPoint
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import com.mermela.nearby.data.remote.dto.nearby.RoamStartRequest
import com.mermela.nearby.data.remote.dto.nearby.RoamTimelineResponse
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

const val ROAM_CONSENT_VERSION = "1.1"

interface RoamRepository {
    suspend fun start(
        categories: List<String>,
        maxRadiusM: Int,
        durationMin: Int,
        notifyEnabled: Boolean,
        notifyIntervalMin: Int,
    ): Result<RoamSessionDto>

    suspend fun ping(sessionId: String, pings: List<RoamPingPoint>): Result<RoamPingBatchResponse>
    suspend fun stop(sessionId: String): Result<Unit>
    suspend fun activeSession(): Result<RoamSessionDto?>
    suspend fun timeline(sessionId: String): Result<RoamTimelineResponse>
    suspend fun listSessions(limit: Int = 20): Result<List<RoamSessionDto>>
    suspend fun deleteSession(sessionId: String): Result<Unit>

    suspend fun getConsent(): Result<RoamConsentDto?>
    suspend fun grantConsent(): Result<RoamConsentDto>
    suspend fun withdrawConsent(): Result<Unit>
    suspend fun wipeHistory(): Result<Unit>

    suspend fun historyDiscoveries(limit: Int = 1000): Result<List<RoamDiscoveryDto>>
}

@Singleton
class RoamRepositoryImpl @Inject constructor(
    private val api: NearbyApiService,
) : RoamRepository {

    override suspend fun start(
        categories: List<String>,
        maxRadiusM: Int,
        durationMin: Int,
        notifyEnabled: Boolean,
        notifyIntervalMin: Int,
    ): Result<RoamSessionDto> = runCatching {
        api.roamStart(
            RoamStartRequest(
                categories = categories,
                maxRadiusM = maxRadiusM,
                durationMin = durationMin,
                notifyEnabled = notifyEnabled,
                notifyIntervalMin = notifyIntervalMin,
            )
        )
    }

    override suspend fun ping(sessionId: String, pings: List<RoamPingPoint>): Result<RoamPingBatchResponse> = runCatching {
        api.roamPing(sessionId, RoamPingBatchRequest(pings))
    }

    override suspend fun stop(sessionId: String): Result<Unit> = runCatching {
        api.roamStop(sessionId)
        Unit
    }

    override suspend fun activeSession(): Result<RoamSessionDto?> = runCatching {
        val response = api.roamActive()
        if (response.code() == 204) null else response.body()
    }

    override suspend fun timeline(sessionId: String): Result<RoamTimelineResponse> = runCatching {
        api.roamTimeline(sessionId)
    }

    override suspend fun listSessions(limit: Int): Result<List<RoamSessionDto>> = runCatching {
        api.roamSessions(limit).items
    }

    override suspend fun deleteSession(sessionId: String): Result<Unit> = runCatching {
        api.roamDeleteSession(sessionId)
        Unit
    }

    override suspend fun getConsent(): Result<RoamConsentDto?> = runCatching {
        val resp = api.roamConsentGet()
        if (resp.code() == 204) null else resp.body()
    }

    override suspend fun grantConsent(): Result<RoamConsentDto> = runCatching {
        val resp = api.roamConsentGrant(
            RoamConsentRequest(
                version = ROAM_CONSENT_VERSION,
                locale = Locale.getDefault().toLanguageTag(),
            )
        )
        resp.body() ?: error("empty consent response")
    }

    override suspend fun withdrawConsent(): Result<Unit> = runCatching {
        api.roamConsentWithdraw()
        Unit
    }

    override suspend fun wipeHistory(): Result<Unit> = runCatching {
        api.roamWipeHistory()
        Unit
    }

    override suspend fun historyDiscoveries(limit: Int): Result<List<RoamDiscoveryDto>> = runCatching {
        api.roamHistoryDiscoveries(limit).items
    }
}
