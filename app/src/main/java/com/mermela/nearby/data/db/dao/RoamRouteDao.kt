package com.mermela.nearby.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.mermela.nearby.data.db.entity.RoamLocalDiscoveryEntity
import com.mermela.nearby.data.db.entity.RoamRouteEntity
import com.mermela.nearby.data.db.entity.RoamRoutePointEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoamRouteDao {

    @Query("SELECT * FROM roam_routes ORDER BY startedAtMillis DESC")
    fun getAllRoutes(): Flow<List<RoamRouteEntity>>

    @Query("SELECT * FROM roam_routes ORDER BY startedAtMillis DESC")
    suspend fun getAllRoutesSync(): List<RoamRouteEntity>

    @Query("SELECT * FROM roam_routes WHERE sessionId = :sessionId")
    suspend fun getRoute(sessionId: String): RoamRouteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoute(route: RoamRouteEntity)

    @Query(
        "UPDATE roam_routes SET status = :status, completedAtMillis = :completedAtMillis, " +
            "totalDistanceMeters = :totalDistanceMeters, updatedAt = :updatedAt WHERE sessionId = :sessionId"
    )
    suspend fun finalizeRoute(
        sessionId: String,
        status: String,
        completedAtMillis: Long,
        totalDistanceMeters: Double,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM roam_routes WHERE sessionId = :sessionId")
    suspend fun deleteRoute(sessionId: String)

    @Query("SELECT * FROM roam_route_points WHERE sessionId = :sessionId ORDER BY seq ASC")
    fun getPoints(sessionId: String): Flow<List<RoamRoutePointEntity>>

    @Query("SELECT * FROM roam_route_points WHERE sessionId = :sessionId ORDER BY seq ASC")
    suspend fun getPointsSync(sessionId: String): List<RoamRoutePointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoint(point: RoamRoutePointEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoints(points: List<RoamRoutePointEntity>)

    @Query("DELETE FROM roam_route_points WHERE sessionId = :sessionId")
    suspend fun deletePoints(sessionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiscoveries(items: List<RoamLocalDiscoveryEntity>)

    @Query("SELECT * FROM roam_discoveries WHERE sessionId = :sessionId ORDER BY discoveredAt ASC")
    suspend fun getDiscoveriesSync(sessionId: String): List<RoamLocalDiscoveryEntity>

    @Query("SELECT * FROM roam_discoveries WHERE sessionId = :sessionId ORDER BY discoveredAt ASC")
    fun observeDiscoveries(sessionId: String): Flow<List<RoamLocalDiscoveryEntity>>

    @Query("DELETE FROM roam_discoveries WHERE sessionId = :sessionId")
    suspend fun deleteDiscoveries(sessionId: String)

    @Transaction
    suspend fun deleteRouteWithPoints(sessionId: String) {
        deletePoints(sessionId)
        deleteDiscoveries(sessionId)
        deleteRoute(sessionId)
    }

    @Transaction
    suspend fun importSession(
        route: RoamRouteEntity,
        points: List<RoamRoutePointEntity>,
        discoveries: List<RoamLocalDiscoveryEntity>,
    ) {
        upsertRoute(route)
        deletePoints(route.sessionId)
        insertPoints(points)
        deleteDiscoveries(route.sessionId)
        insertDiscoveries(discoveries)
    }
}
