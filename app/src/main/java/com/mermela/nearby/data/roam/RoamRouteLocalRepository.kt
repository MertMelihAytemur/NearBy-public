package com.mermela.nearby.data.roam

import com.mermela.nearby.data.db.entity.RoamRouteEntity
import com.mermela.nearby.data.db.entity.RoamRoutePointEntity
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import kotlinx.coroutines.flow.Flow

interface RoamRouteLocalRepository {

    fun observeRoutes(): Flow<List<RoamRouteEntity>>

    fun observePoints(sessionId: String): Flow<List<RoamRoutePointEntity>>

    fun observeDiscoveries(sessionId: String): Flow<List<RoamDiscoveryDto>>

    suspend fun getRoute(sessionId: String): RoamRouteEntity?

    suspend fun getPoints(sessionId: String): List<RoamRoutePointEntity>

    suspend fun getDiscoveries(sessionId: String): List<RoamDiscoveryDto>

    suspend fun saveDiscoveries(sessionId: String, discoveries: List<RoamDiscoveryDto>)

    suspend fun exportBundle(): RoamExportBundle

    suspend fun importBundle(bundle: RoamExportBundle): Int

    suspend fun startRoute(
        sessionId: String,
        startedAtMillis: Long,
        endsAtMillis: Long,
        plannedDurationMin: Int,
    )

    suspend fun appendPoint(
        sessionId: String,
        seq: Int,
        lat: Double,
        lng: Double,
        accuracyM: Double?,
        tsMillis: Long,
    )

    suspend fun finalizeRoute(sessionId: String)

    suspend fun deleteRoute(sessionId: String)
}
