package com.mermela.nearby.domain.mapper

import com.mermela.nearby.data.db.entity.RouteEntity
import com.mermela.nearby.data.db.entity.RouteStopEntity
import com.mermela.nearby.domain.model.Route
import com.mermela.nearby.domain.model.RouteStop

/**
 * Mappers for Route domain model and database entities.
 */

fun RouteEntity.toDomain(stops: List<RouteStopEntity>): Route {
    return Route(
        id = id,
        name = name,
        stops = stops.map { it.toDomain() }.sortedBy { it.order },
        totalDistanceMeters = totalDistanceMeters,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun RouteStopEntity.toDomain(): RouteStop {
    return RouteStop(
        id = id,
        order = order,
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
        placeId = placeId,
        rating = rating,
        photoReference = photoReference,
        distanceFromPrevious = distanceFromPrevious
    )
}

fun Route.toEntity(): RouteEntity {
    return RouteEntity(
        id = id,
        name = name,
        totalDistanceMeters = totalDistanceMeters,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun RouteStop.toEntity(routeId: String): RouteStopEntity {
    return RouteStopEntity(
        id = id,
        routeId = routeId,
        order = order,
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
        placeId = placeId,
        rating = rating,
        photoReference = photoReference,
        distanceFromPrevious = distanceFromPrevious
    )
}

fun Route.toStopEntities(): List<RouteStopEntity> {
    return stops.map { it.toEntity(id) }
}
