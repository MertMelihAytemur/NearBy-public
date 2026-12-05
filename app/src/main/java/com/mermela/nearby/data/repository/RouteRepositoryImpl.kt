package com.mermela.nearby.data.repository

import com.mermela.nearby.data.db.dao.RouteDao
import com.mermela.nearby.domain.mapper.toDomain
import com.mermela.nearby.domain.mapper.toEntity
import com.mermela.nearby.domain.mapper.toStopEntities
import com.mermela.nearby.domain.model.Route
import com.mermela.nearby.domain.repository.RouteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of RouteRepository using Room database.
 */
@Singleton
class RouteRepositoryImpl @Inject constructor(
    private val routeDao: RouteDao
) : RouteRepository {
    
    override fun getAllRoutes(): Flow<List<Route>> {
        return routeDao.getAllRoutes().map { routeEntities ->
            routeEntities.map { routeEntity ->
                val stops = routeDao.getStopsForRouteSync(routeEntity.id)
                routeEntity.toDomain(stops)
            }
        }
    }
    
    override suspend fun getRouteById(routeId: String): Route? {
        val routeEntity = routeDao.getRouteById(routeId) ?: return null
        val stops = routeDao.getStopsForRouteSync(routeId)
        return routeEntity.toDomain(stops)
    }
    
    override suspend fun saveRoute(route: Route) {
        routeDao.saveRouteWithStops(
            route = route.toEntity(),
            stops = route.toStopEntities()
        )
    }
    
    override suspend fun deleteRoute(routeId: String) {
        routeDao.deleteRouteWithStops(routeId)
    }
    
    override suspend fun updateRouteName(routeId: String, name: String) {
        routeDao.updateRouteName(routeId, name)
    }
    
    override fun getRoutesCount(): Flow<Int> {
        return routeDao.getRoutesCount()
    }
}
