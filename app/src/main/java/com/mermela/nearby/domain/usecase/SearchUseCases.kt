package com.mermela.nearby.domain.usecase

import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.model.Place
import com.mermela.nearby.domain.model.SearchFilters
import com.mermela.nearby.domain.repository.LocationRepository
import com.mermela.nearby.domain.repository.PlacesRepository
import javax.inject.Inject

/**
 * Use case for searching places with text query.
 */
class SearchPlacesUseCase @Inject constructor(
    private val placesRepository: PlacesRepository,
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(
        query: String,
        location: LatLng? = null,
        radiusMeters: Int = 5000,
        filters: SearchFilters = SearchFilters()
    ): Result<List<Place>> {
        // Use provided location or get current location
        val searchLocation = location ?: locationRepository.getCurrentLocation().getOrNull()
            ?: return Result.failure(LocationNotAvailableException())
        
        return placesRepository.searchPlaces(query, searchLocation, radiusMeters, filters)
    }
}

/**
 * Use case for searching places by category/type.
 */
class SearchPlacesByCategoryUseCase @Inject constructor(
    private val placesRepository: PlacesRepository,
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(
        placeType: String,
        location: LatLng? = null,
        filters: SearchFilters = SearchFilters()
    ): Result<List<Place>> {
        val searchLocation = location ?: locationRepository.getCurrentLocation().getOrNull()
            ?: return Result.failure(LocationNotAvailableException())

        return placesRepository.searchPlacesByType(placeType, searchLocation, filters)
    }
}

/**
 * Use case for batch searching places by multiple categories in a single request.
 * Returns results grouped by place type.
 */
class SearchPlacesByCategoriesBatchUseCase @Inject constructor(
    private val placesRepository: PlacesRepository,
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(
        placeTypes: List<String>,
        location: LatLng? = null,
        filters: SearchFilters = SearchFilters(),
        maxResultsPerType: Int = 10,
        forceRefresh: Boolean = false,
        personalize: Boolean = false,
    ): Result<Map<String, List<Place>>> {
        val searchLocation = location ?: locationRepository.getCurrentLocation().getOrNull()
            ?: return Result.failure(LocationNotAvailableException())

        return placesRepository.searchPlacesByTypesBatch(
            placeTypes = placeTypes,
            location = searchLocation,
            filters = filters,
            maxResultsPerType = maxResultsPerType,
            forceRefresh = forceRefresh,
            personalize = personalize,
        )
    }
}

/**
 * Use case for getting place details.
 */
class GetPlaceDetailsUseCase @Inject constructor(
    private val placesRepository: PlacesRepository
) {
    suspend operator fun invoke(placeId: String): Result<Place> {
        return placesRepository.getPlaceDetails(placeId)
    }
}

/**
 * Use case for getting autocomplete suggestions.
 */
class GetAutocompleteSuggestionsUseCase @Inject constructor(
    private val placesRepository: PlacesRepository,
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(
        query: String,
        location: LatLng? = null,
        radiusMeters: Int = 50000
    ): Result<List<com.mermela.nearby.domain.repository.AutocompletePrediction>> {
        val biasLocation = location
            ?: locationRepository.getLastKnownLocation().getOrNull()
            ?: locationRepository.getDefaultLocation()
        return placesRepository.getAutocompleteSuggestions(query, biasLocation, radiusMeters)
    }
}

/**
 * Exception thrown when location is not available.
 */
class LocationNotAvailableException : Exception("Location not available. Please enable location services.")

/**
 * Use case to resolve photo URI from a photo reference.
 */
class GetPlacePhotoUseCase @Inject constructor(
    private val placesRepository: PlacesRepository
) {
    suspend operator fun invoke(photoReference: String): Result<String> {
        return placesRepository.getResolvedPhotoUri(photoReference)
    }
}

/**
 * Use case to get coordinates for a place ID.
 * Used for location-based search after selecting a location.
 */
class GetPlaceCoordinatesUseCase @Inject constructor(
    private val placesRepository: PlacesRepository
) {
    suspend operator fun invoke(placeId: String): Result<com.mermela.nearby.domain.model.LatLng> {
        return placesRepository.getPlaceCoordinates(placeId)
    }
}
