package com.mermela.nearby.domain.usecase

import com.mermela.nearby.data.collections.AssistantCollectionsRepository
import com.mermela.nearby.data.remote.PremiumRequiredException
import com.mermela.nearby.data.subscription.SubscriptionManager
import com.mermela.nearby.domain.model.Place
import com.mermela.nearby.domain.model.SavedPlace
import com.mermela.nearby.domain.model.SubscriptionConstants
import com.mermela.nearby.domain.repository.SavedPlacesRepository
import com.mermela.nearby.ui.screens.favorites.CollectionPlace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

sealed class SaveToggleResult {
    data class Success(val isSaved: Boolean) : SaveToggleResult()
    data object LimitReached : SaveToggleResult()
}

/**
 * Use case for getting all saved places.
 */
class GetSavedPlacesUseCase @Inject constructor(
    private val savedPlacesRepository: SavedPlacesRepository
) {
    operator fun invoke(): Flow<List<SavedPlace>> {
        return savedPlacesRepository.getSavedPlaces()
    }
}

/**
 * Use case for checking if a place is saved.
 */
class IsPlaceSavedUseCase @Inject constructor(
    private val savedPlacesRepository: SavedPlacesRepository
) {
    operator fun invoke(placeId: String): Flow<Boolean> {
        return savedPlacesRepository.isPlaceSaved(placeId)
    }
}

/**
 * Use case for toggling save status of a place.
 */
class ToggleSavePlaceUseCase @Inject constructor(
    private val savedPlacesRepository: SavedPlacesRepository,
    private val subscriptionManager: SubscriptionManager,
    private val assistantCollections: AssistantCollectionsRepository,
) {
    suspend operator fun invoke(place: Place): SaveToggleResult {
        // Check if user is trying to unsave — always allow
        val isCurrentlySaved = savedPlacesRepository.isPlaceSaved(place.placeId).first()
        if (isCurrentlySaved) {
            val savedPlace = place.toSavedPlace()
            savedPlacesRepository.toggleSavePlace(savedPlace)
            // v2 mirror: keep the assistant "Kaydedilenler" tab in sync
            runCatching {
                assistantCollections.toggleSaved(
                    place = place.toCollectionPlace(),
                    latitude = place.latitude,
                    longitude = place.longitude,
                    saved = false,
                )
            }
            return SaveToggleResult.Success(isSaved = false)
        }

        // User is trying to save — check limit for free users (client-side)
        if (!subscriptionManager.isProUser()) {
            val currentCount = savedPlacesRepository.getSavedPlacesCount().first()
            if (currentCount >= SubscriptionConstants.FREE_SAVED_PLACES_LIMIT) {
                return SaveToggleResult.LimitReached
            }
        }

        return try {
            val savedPlace = place.toSavedPlace()
            savedPlacesRepository.toggleSavePlace(savedPlace)
            // v2 mirror — the assistant favorites surface reads from
            // user_place_collections, not v1 saved_places, so without
            // this call Place Details saves never showed up there.
            runCatching {
                assistantCollections.toggleSaved(
                    place = place.toCollectionPlace(),
                    latitude = place.latitude,
                    longitude = place.longitude,
                    saved = true,
                )
            }
            SaveToggleResult.Success(isSaved = true)
        } catch (e: PremiumRequiredException) {
            SaveToggleResult.LimitReached
        }
    }

    private fun Place.toCollectionPlace(): CollectionPlace =
        CollectionPlace(
            placeId = placeId,
            name = name,
            subtitle = address,
            thumbnailUrl = firstPhotoUrl,
        )

    private fun Place.toSavedPlace() = SavedPlace(
        placeId = placeId,
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
        rating = rating,
        photoReferences = listOfNotNull(firstPhotoUrl)
    )
}

/**
 * Use case for removing a saved place.
 */
class RemoveSavedPlaceUseCase @Inject constructor(
    private val savedPlacesRepository: SavedPlacesRepository
) {
    suspend operator fun invoke(placeId: String) {
        savedPlacesRepository.removePlace(placeId)
    }
}
/**
 * Use case for syncing saved places with backend.
 */
class SyncSavedPlacesUseCase @Inject constructor(
    private val savedPlacesRepository: SavedPlacesRepository
) {
    suspend operator fun invoke() {
        savedPlacesRepository.syncWithBackend()
    }
}
