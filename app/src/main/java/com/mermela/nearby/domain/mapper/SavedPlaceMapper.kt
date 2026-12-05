package com.mermela.nearby.domain.mapper

import com.mermela.nearby.data.db.entity.SavedPlaceEntity
import com.mermela.nearby.domain.model.SavedPlace

/**
 * Mapper functions for SavedPlace entity <-> domain model conversions.
 */

fun SavedPlaceEntity.toDomain(): SavedPlace {
    return SavedPlace(
        placeId = placeId,
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
        rating = rating,
        photoReferences = photoReference?.let { listOf(it) } ?: emptyList(),
        savedAt = savedAt,
        note = note
    )
}

fun SavedPlace.toEntity(): SavedPlaceEntity {
    return SavedPlaceEntity(
        placeId = placeId,
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
        rating = rating,
        photoReference = photoReferences.firstOrNull(),
        savedAt = savedAt,
        note = note
    )
}

fun List<SavedPlaceEntity>.toDomainList(): List<SavedPlace> = map { it.toDomain() }
