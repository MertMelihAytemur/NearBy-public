package com.mermela.nearby.data.collections

import com.mermela.nearby.ui.screens.favorites.CollectionPlace
import com.mermela.nearby.ui.screens.favorites.CollectionSummary
import com.mermela.nearby.ui.screens.favorites.CollectionType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Domain-shaped wrapper over [AssistantCollectionsApi]. Maps the wire
 * DTOs onto the same data classes the Favoriler UI already uses
 * (`assistant.ui.favorites.*`) so the screens didn't need to grow a
 * second model layer when the mock-data scaffold got replaced.
 *
 * All methods return [Result] — surfaces can render an error card on
 * failure without needing try/catch in composables.
 */
interface AssistantCollectionsRepository {
    suspend fun loadSummaries(): Result<List<CollectionSummary>>
    suspend fun loadList(
        type: CollectionType,
        limit: Int = 50,
        offset: Int = 0,
    ): Result<CollectionListPage>
    suspend fun postViewed(place: CollectionPlace, latitude: Double?, longitude: Double?): Result<Unit>
    suspend fun toggleSaved(
        place: CollectionPlace,
        latitude: Double?,
        longitude: Double?,
        saved: Boolean,
    ): Result<Unit>
    suspend fun remove(type: CollectionType, placeId: String): Result<Unit>
}

data class CollectionListPage(
    val items: List<CollectionPlace>,
    val nextOffset: Int?,
)

@Singleton
class AssistantCollectionsRepositoryImpl @Inject constructor(
    private val api: AssistantCollectionsApi,
) : AssistantCollectionsRepository {

    override suspend fun loadSummaries(): Result<List<CollectionSummary>> = runCatching {
        val response = api.getSummaries()
        // Server returns all 3 collection types even when empty. If the
        // wire shape ever ships an unknown enum string, drop that row
        // rather than crashing the screen.
        val byType = response.collections.associate { it.type to it }
        CollectionType.entries.map { type ->
            val dto = byType[type.name]
            CollectionSummary(
                type = type,
                count = dto?.count ?: 0,
                thumbnailUrls = dto?.thumbnailUrls.orEmpty(),
            )
        }
    }

    override suspend fun loadList(
        type: CollectionType,
        limit: Int,
        offset: Int,
    ): Result<CollectionListPage> = runCatching {
        val response = api.listCollection(type = type.name, limit = limit, offset = offset)
        CollectionListPage(
            items = response.items.map { it.toDomain() },
            nextOffset = response.nextOffset,
        )
    }

    override suspend fun postViewed(
        place: CollectionPlace,
        latitude: Double?,
        longitude: Double?,
    ): Result<Unit> = runCatching {
        api.postViewed(
            PlaceUpsertRequestDto(
                placeId = place.placeId,
                name = place.name,
                subtitle = place.subtitle,
                thumbnailUrl = place.thumbnailUrl,
                latitude = latitude,
                longitude = longitude,
            )
        )
    }

    override suspend fun toggleSaved(
        place: CollectionPlace,
        latitude: Double?,
        longitude: Double?,
        saved: Boolean,
    ): Result<Unit> = runCatching {
        api.postSaved(
            SaveToggleRequestDto(
                placeId = place.placeId,
                name = place.name,
                subtitle = place.subtitle,
                thumbnailUrl = place.thumbnailUrl,
                latitude = latitude,
                longitude = longitude,
                saved = saved,
            )
        )
    }

    override suspend fun remove(type: CollectionType, placeId: String): Result<Unit> = runCatching {
        api.deleteFromCollection(type = type.name, placeId = placeId)
    }
}

private fun CollectionPlaceItemDto.toDomain(): CollectionPlace = CollectionPlace(
    placeId = placeId,
    name = name,
    subtitle = subtitle,
    thumbnailUrl = thumbnailUrl,
    latitude = latitude,
    longitude = longitude,
)
