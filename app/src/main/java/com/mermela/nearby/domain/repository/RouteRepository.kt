package com.mermela.nearby.domain.repository

import com.mermela.nearby.domain.model.Route
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for route operations.
 */
interface RouteRepository {
    
    /**
     * Get all saved routes.
     */
    fun getAllRoutes(): Flow<List<Route>>
    
    /**
     * Get a specific route by ID.
     */
    suspend fun getRouteById(routeId: String): Route?
    
    /**
     * Save a new route or update existing.
     */
    suspend fun saveRoute(route: Route)
    
    /**
     * Delete a route.
     */
    suspend fun deleteRoute(routeId: String)
    
    /**
     * Update route name.
     */
    suspend fun updateRouteName(routeId: String, name: String)
    
    /**
     * Get count of saved routes.
     */
    fun getRoutesCount(): Flow<Int>
}
