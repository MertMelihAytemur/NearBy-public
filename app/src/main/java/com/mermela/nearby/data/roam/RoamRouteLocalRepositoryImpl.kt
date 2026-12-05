package com.mermela.nearby.data.roam

import com.mermela.nearby.data.db.dao.RoamRouteDao
import com.mermela.nearby.data.db.entity.RoamLocalDiscoveryEntity
import com.mermela.nearby.data.db.entity.RoamRouteEntity
import com.mermela.nearby.data.db.entity.RoamRoutePointEntity
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class RoamRouteLocalRepositoryImpl @Inject constructor(
    private val dao: RoamRouteDao,
) : RoamRouteLocalRepository {

    override fun observeRoutes(): Flow<List<RoamRouteEntity>> = dao.getAllRoutes()

    override fun observePoints(sessionId: String): Flow<List<RoamRoutePointEntity>> =
        dao.getPoints(sessionId)

    override fun observeDiscoveries(sessionId: String): Flow<List<RoamDiscoveryDto>> =
        dao.observeDiscoveries(sessionId).map { list -> list.map { it.toDto() } }

    override suspend fun getRoute(sessionId: String): RoamRouteEntity? = dao.getRoute(sessionId)

    override suspend fun getPoints(sessionId: String): List<RoamRoutePointEntity> =
        dao.getPointsSync(sessionId)

    override suspend fun getDiscoveries(sessionId: String): List<RoamDiscoveryDto> =
        dao.getDiscoveriesSync(sessionId).map { it.toDto() }

    override suspend fun saveDiscoveries(sessionId: String, discoveries: List<RoamDiscoveryDto>) {
        if (discoveries.isEmpty()) return
        dao.insertDiscoveries(discoveries.map { it.toEntity(sessionId) })
    }

    override suspend fun exportBundle(): RoamExportBundle {
        val sessions = dao.getAllRoutesSync().map { route ->
            RoamExportSession(
                sessionId = route.sessionId,
                startedAtMillis = route.startedAtMillis,
                endsAtMillis = route.endsAtMillis,
                completedAtMillis = route.completedAtMillis,
                status = route.status,
                plannedDurationMin = route.plannedDurationMin,
                totalDistanceMeters = route.totalDistanceMeters,
                points = dao.getPointsSync(route.sessionId).map { p ->
                    RoamExportPoint(p.seq, p.lat, p.lng, p.accuracyM, p.tsMillis)
                },
                discoveries = dao.getDiscoveriesSync(route.sessionId).map { d ->
                    RoamExportDiscovery(
                        placeId = d.placeId,
                        name = d.name,
                        lat = d.lat,
                        lng = d.lng,
                        category = d.category,
                        distanceM = d.distanceM,
                        rating = d.rating,
                        ratingCount = d.ratingCount,
                        photo = d.photo,
                        address = d.address,
                        discoveredAt = d.discoveredAt,
                    )
                },
            )
        }
        return RoamExportBundle(exportedAtMillis = System.currentTimeMillis(), sessions = sessions)
    }

    override suspend fun importBundle(bundle: RoamExportBundle): Int {
        bundle.sessions.forEach { s ->
            dao.importSession(
                route = RoamRouteEntity(
                    sessionId = s.sessionId,
                    startedAtMillis = s.startedAtMillis,
                    endsAtMillis = s.endsAtMillis,
                    completedAtMillis = s.completedAtMillis,
                    status = s.status,
                    plannedDurationMin = s.plannedDurationMin,
                    totalDistanceMeters = s.totalDistanceMeters,
                ),
                points = s.points.map { p ->
                    RoamRoutePointEntity(
                        sessionId = s.sessionId,
                        seq = p.seq,
                        lat = p.lat,
                        lng = p.lng,
                        accuracyM = p.accuracyM,
                        tsMillis = p.tsMillis,
                    )
                },
                discoveries = s.discoveries.map { d ->
                    RoamLocalDiscoveryEntity(
                        sessionId = s.sessionId,
                        placeId = d.placeId,
                        name = d.name,
                        lat = d.lat,
                        lng = d.lng,
                        category = d.category,
                        distanceM = d.distanceM,
                        rating = d.rating,
                        ratingCount = d.ratingCount,
                        photo = d.photo,
                        address = d.address,
                        discoveredAt = d.discoveredAt,
                    )
                },
            )
        }
        return bundle.sessions.size
    }

    override suspend fun startRoute(
        sessionId: String,
        startedAtMillis: Long,
        endsAtMillis: Long,
        plannedDurationMin: Int,
    ) {
        dao.upsertRoute(
            RoamRouteEntity(
                sessionId = sessionId,
                startedAtMillis = startedAtMillis,
                endsAtMillis = endsAtMillis,
                status = STATUS_ACTIVE,
                plannedDurationMin = plannedDurationMin,
            )
        )
    }

    override suspend fun appendPoint(
        sessionId: String,
        seq: Int,
        lat: Double,
        lng: Double,
        accuracyM: Double?,
        tsMillis: Long,
    ) {
        dao.insertPoint(
            RoamRoutePointEntity(
                sessionId = sessionId,
                seq = seq,
                lat = lat,
                lng = lng,
                accuracyM = accuracyM,
                tsMillis = tsMillis,
            )
        )
    }

    override suspend fun finalizeRoute(sessionId: String) {
        val points = dao.getPointsSync(sessionId)
        dao.finalizeRoute(
            sessionId = sessionId,
            status = STATUS_COMPLETED,
            completedAtMillis = System.currentTimeMillis(),
            totalDistanceMeters = totalDistanceMeters(points),
        )
    }

    override suspend fun deleteRoute(sessionId: String) = dao.deleteRouteWithPoints(sessionId)

    private fun totalDistanceMeters(points: List<RoamRoutePointEntity>): Double {
        if (points.size < 2) return 0.0
        var sum = 0.0
        for (i in 1 until points.size) {
            sum += haversine(points[i - 1].lat, points[i - 1].lng, points[i].lat, points[i].lng)
        }
        return sum
    }

    private fun haversine(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2.0)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    companion object {
        const val STATUS_ACTIVE = "active"
        const val STATUS_COMPLETED = "completed"
    }
}

private fun RoamLocalDiscoveryEntity.toDto(): RoamDiscoveryDto = RoamDiscoveryDto(
    id = "$sessionId:$placeId",
    placeId = placeId,
    name = name,
    lat = lat,
    lng = lng,
    category = category,
    distanceM = distanceM,
    rating = rating,
    ratingCount = ratingCount,
    photo = photo,
    address = address,
    discoveredAt = discoveredAt,
)

private fun RoamDiscoveryDto.toEntity(sessionId: String): RoamLocalDiscoveryEntity = RoamLocalDiscoveryEntity(
    sessionId = sessionId,
    placeId = placeId,
    name = name,
    lat = lat,
    lng = lng,
    category = category,
    distanceM = distanceM,
    rating = rating,
    ratingCount = ratingCount,
    photo = photo,
    address = address,
    discoveredAt = discoveredAt,
)
