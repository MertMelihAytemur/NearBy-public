package com.mermela.nearby.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.mermela.nearby.data.db.entity.RouteEntity
import com.mermela.nearby.data.db.entity.RouteStopEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for routes.
 */
@Dao
interface RouteDao {
    
    // Route operations
    @Query("SELECT * FROM routes ORDER BY updatedAt DESC")
    fun getAllRoutes(): Flow<List<RouteEntity>>
    
    @Query("SELECT * FROM routes WHERE id = :routeId")
    suspend fun getRouteById(routeId: String): RouteEntity?
    
    @Query("SELECT COUNT(*) FROM routes")
    fun getRoutesCount(): Flow<Int>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoute(route: RouteEntity)
    
    @Query("DELETE FROM routes WHERE id = :routeId")
    suspend fun deleteRoute(routeId: String)
    
    @Query("UPDATE routes SET name = :name, updatedAt = :updatedAt WHERE id = :routeId")
    suspend fun updateRouteName(routeId: String, name: String, updatedAt: Long = System.currentTimeMillis())
    
    @Query("UPDATE routes SET totalDistanceMeters = :distance, updatedAt = :updatedAt WHERE id = :routeId")
    suspend fun updateRouteDistance(routeId: String, distance: Double, updatedAt: Long = System.currentTimeMillis())
    
    // Route Stop operations
    @Query("SELECT * FROM route_stops WHERE routeId = :routeId ORDER BY `order` ASC")
    fun getStopsForRoute(routeId: String): Flow<List<RouteStopEntity>>
    
    @Query("SELECT * FROM route_stops WHERE routeId = :routeId ORDER BY `order` ASC")
    suspend fun getStopsForRouteSync(routeId: String): List<RouteStopEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStop(stop: RouteStopEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStops(stops: List<RouteStopEntity>)
    
    @Query("DELETE FROM route_stops WHERE routeId = :routeId")
    suspend fun deleteStopsForRoute(routeId: String)
    
    @Query("DELETE FROM route_stops WHERE id = :stopId AND routeId = :routeId")
    suspend fun deleteStop(routeId: String, stopId: String)
    
    // Transaction to save a route with all its stops
    @Transaction
    suspend fun saveRouteWithStops(route: RouteEntity, stops: List<RouteStopEntity>) {
        deleteStopsForRoute(route.id)
        insertRoute(route)
        insertStops(stops)
    }
    
    // Transaction to delete a route with all its stops
    @Transaction
    suspend fun deleteRouteWithStops(routeId: String) {
        deleteStopsForRoute(routeId)
        deleteRoute(routeId)
    }
}
