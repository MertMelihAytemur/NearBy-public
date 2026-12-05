package com.mermela.nearby.data.repository

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.domain.mapper.toDomain
import com.mermela.nearby.domain.mapper.toDomainFromRemote
import com.mermela.nearby.domain.mapper.toDomainPredictions
import com.mermela.nearby.domain.mapper.toRemoteList
import com.mermela.nearby.data.remote.PremiumRequiredException
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.PhotoRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteAutocompleteRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteBatchNearbySearchRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteNearbySearchRequest
import com.mermela.nearby.data.remote.dto.nearby.RemotePlaceSearchRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteSearchFilters
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.model.Place
import com.mermela.nearby.domain.model.SearchFilters
import com.mermela.nearby.domain.repository.AutocompletePrediction
import com.mermela.nearby.domain.repository.PagedPlacesResult
import com.mermela.nearby.domain.repository.PlacesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of PlacesRepository using Google Places SDK.
 */
@Singleton
class PlacesRepositoryImpl @Inject constructor(
    private val apiService: NearbyApiService,
    private val crashReporter: CrashReporter
) : PlacesRepository {
    
    // In-memory cache for place details to reduce API calls
    private val detailsCache = ConcurrentHashMap<String, Pair<Place, Long>>()
    private val cacheTtlMs = 30 * 60 * 1000L

    private val _showAdsEvent = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    override val showAdsEvent: SharedFlow<Boolean> = _showAdsEvent.asSharedFlow()

    override suspend fun searchPlaces(
        query: String,
        location: LatLng?,
        radiusMeters: Int?,
        filters: SearchFilters
    ): Result<List<Place>> = withContext(Dispatchers.IO) {
        searchPlacesPaged(
            query = query,
            location = location,
            radiusMeters = radiusMeters,
            filters = filters
        ).map { it.places }
    }

    override suspend fun searchPlacesPaged(
        query: String,
        location: LatLng?,
        radiusMeters: Int?,
        filters: SearchFilters,
        page: Int,
        pageSize: Int
    ): Result<PagedPlacesResult> = withContext(Dispatchers.IO) {
        try {
            val request = RemotePlaceSearchRequest(
                query = query,
                latitude = location?.latitude,
                longitude = location?.longitude,
                radiusMeters = radiusMeters,
                filters = RemoteSearchFilters(
                    openNow = filters.openNow,
                    topRated = filters.topRated,
                    maxDistanceKm = filters.maxDistanceKm,
                    minRating = filters.minRating
                ),
                maxResultCount = pageSize,
                page = page
            )
            
            val response = apiService.searchPlaces(request)
            if (response.showAds) _showAdsEvent.tryEmit(true)
            if (response.success && response.data != null) {
                Result.success(
                    PagedPlacesResult(
                        places = response.data.places.toDomainFromRemote(),
                        page = response.data.page,
                        pageSize = response.data.pageSize,
                        hasMore = response.data.hasMore,
                        totalCount = response.data.totalCount
                    )
                )
            } else {
                val throwable = IllegalStateException(response.error?.userFacing ?: "Search failed")
                crashReporter.recordHandledException(throwable, "PlacesRepositoryImpl.searchPlacesPaged")
                Result.failure(throwable)
            }
        } catch (e: HttpException) {
            crashReporter.recordHandledException(e, "PlacesRepositoryImpl.searchPlacesPaged")
            Timber.e(e, "Error searching places"); Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error searching places")
            crashReporter.recordHandledException(e, "PlacesRepositoryImpl.searchPlacesPaged")
            Result.failure(e)
        }
    }
    
    override suspend fun searchPlacesByType(
        placeType: String,
        location: LatLng,
        filters: SearchFilters
    ): Result<List<Place>> = withContext(Dispatchers.IO) {
        searchPlacesByTypePaged(
            placeType = placeType,
            location = location,
            filters = filters
        ).map { it.places }
    }

    override suspend fun searchPlacesByTypePaged(
        placeType: String,
        location: LatLng,
        filters: SearchFilters,
        page: Int,
        pageSize: Int,
        forceRefresh: Boolean
    ): Result<PagedPlacesResult> = withContext(Dispatchers.IO) {
        try {
            val request = RemoteNearbySearchRequest(
                placeType = placeType,
                latitude = location.latitude,
                longitude = location.longitude,
                filters = RemoteSearchFilters(
                    openNow = filters.openNow,
                    topRated = filters.topRated,
                    maxDistanceKm = filters.maxDistanceKm,
                    minRating = filters.minRating
                ),
                page = page,
                pageSize = pageSize,
                forceRefresh = forceRefresh
            )

            val response = apiService.searchNearby(request)
            if (response.showAds) _showAdsEvent.tryEmit(true)
            if (response.success && response.data != null) {
                val places = response.data.places.toDomainFromRemote()
                Result.success(
                    PagedPlacesResult(
                        places = places,
                        page = response.data.page,
                        pageSize = response.data.pageSize,
                        hasMore = response.data.hasMore,
                        totalCount = response.data.totalCount
                    )
                )
            } else {
                val throwable = IllegalStateException(response.error?.userFacing ?: "Nearby search failed")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "PlacesRepositoryImpl.searchPlacesByTypePaged",
                    extras = mapOf("place_type" to placeType)
                )
                Result.failure(throwable)
            }
        } catch (e: HttpException) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.searchPlacesByTypePaged",
                extras = mapOf("place_type" to placeType)
            )
            Timber.e(e, "Error searching places by type"); Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error searching places by type")
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.searchPlacesByTypePaged",
                extras = mapOf("place_type" to placeType)
            )
            Result.failure(e)
        }
    }
    
    override suspend fun searchPlacesByTypesBatch(
        placeTypes: List<String>,
        location: LatLng,
        filters: SearchFilters,
        maxResultsPerType: Int,
        forceRefresh: Boolean,
        personalize: Boolean,
    ): Result<Map<String, List<Place>>> = withContext(Dispatchers.IO) {
        try {
            val request = RemoteBatchNearbySearchRequest(
                placeTypes = placeTypes,
                latitude = location.latitude,
                longitude = location.longitude,
                filters = RemoteSearchFilters(
                    openNow = filters.openNow,
                    topRated = filters.topRated,
                    maxDistanceKm = filters.maxDistanceKm,
                    minRating = filters.minRating
                ),
                maxResultsPerType = maxResultsPerType,
                forceRefresh = forceRefresh,
                personalize = personalize,
            )

            val response = apiService.searchNearbyBatch(request)
            if (response.showAds) _showAdsEvent.tryEmit(true)
            if (response.success && response.data != null) {
                val domainResults = response.data.results.mapValues { (_, places) ->
                    places.toDomainFromRemote()
                }
                Result.success(domainResults)
            } else {
                val throwable = IllegalStateException(response.error?.userFacing ?: "Batch nearby search failed")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "PlacesRepositoryImpl.searchPlacesByTypesBatch",
                    extras = mapOf("type_count" to placeTypes.size.toString())
                )
                Result.failure(throwable)
            }
        } catch (e: HttpException) {
            crashReporter.recordHandledException(e, "PlacesRepositoryImpl.searchPlacesByTypesBatch")
            Timber.e(e, "Error in batch nearby search"); Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error in batch nearby search")
            crashReporter.recordHandledException(e, "PlacesRepositoryImpl.searchPlacesByTypesBatch")
            Result.failure(e)
        }
    }
    
    override suspend fun getPlaceDetails(placeId: String): Result<Place> = withContext(Dispatchers.IO) {
        // Check cache first
        detailsCache[placeId]?.let { (cachedPlace, timestamp) ->
            if (System.currentTimeMillis() - timestamp < cacheTtlMs) {
                return@withContext Result.success(cachedPlace)
            } else {
                detailsCache.remove(placeId)
            }
        }
        
        try {
            val response = apiService.getPlaceDetails(placeId)
            if (response.showAds) _showAdsEvent.tryEmit(true)
            if (response.success && response.data != null) {
                val place = response.data.toDomain()
                detailsCache[placeId] = place to System.currentTimeMillis()
                Result.success(place)
            } else {
                val throwable = IllegalStateException(response.error?.userFacing ?: "Failed to fetch place details")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "PlacesRepositoryImpl.getPlaceDetails",
                    extras = mapOf("place_id" to placeId)
                )
                Result.failure(throwable)
            }
        } catch (e: HttpException) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.getPlaceDetails",
                extras = mapOf("place_id" to placeId)
            )
            Timber.e(e, "Error fetching place details"); Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error fetching place details")
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.getPlaceDetails",
                extras = mapOf("place_id" to placeId)
            )
            Result.failure(e)
        }
    }
    
    override suspend fun getPlaceCoordinates(placeId: String): Result<LatLng> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getPlaceDetails(placeId) // Details has coordinates
            if (response.success && response.data != null) {
                Result.success(LatLng(response.data.latitude, response.data.longitude))
            } else {
                val throwable = IllegalStateException(response.error?.userFacing ?: "Failed to fetch coordinates")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "PlacesRepositoryImpl.getPlaceCoordinates",
                    extras = mapOf("place_id" to placeId)
                )
                Result.failure(throwable)
            }
        } catch (e: Exception) {
            Timber.e(e, "Error fetching place coordinates")
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.getPlaceCoordinates",
                extras = mapOf("place_id" to placeId)
            )
            Result.failure(e)
        }
    }
    
    override suspend fun getAutocompleteSuggestions(
        query: String,
        location: LatLng?,
        radiusMeters: Int
    ): Result<List<AutocompletePrediction>> = withContext(Dispatchers.IO) {
        try {
            val request = RemoteAutocompleteRequest(
                query = query,
                latitude = location?.latitude,
                longitude = location?.longitude,
                radiusMeters = radiusMeters
            )
            
            val response = apiService.getAutocomplete(request)
            if (response.success && response.data != null) {
                Result.success(response.data.predictions.toDomainPredictions())
            } else {
                val throwable = IllegalStateException(response.error?.userFacing ?: "Autocomplete failed")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "PlacesRepositoryImpl.getAutocompleteSuggestions",
                    extras = mapOf("query" to query.take(80))
                )
                Result.failure(throwable)
            }
        } catch (e: HttpException) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.getAutocompleteSuggestions",
                extras = mapOf("query" to query.take(80))
            )
            Timber.e(e, "Error getting autocomplete suggestions"); Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error getting autocomplete suggestions")
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.getAutocompleteSuggestions",
                extras = mapOf("query" to query.take(80))
            )
            Result.failure(e)
        }
    }
    
    override fun getPhotoUrl(photoReference: String, maxWidth: Int): String {
        return "PLACE_HOLDER/v1/places/photo-redirect/$photoReference?maxWidth=$maxWidth"
    }
    
    override suspend fun getResolvedPhotoUri(
        photoReference: String,
        maxWidth: Int,
        maxHeight: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val request = PhotoRequest(
                photoReference = photoReference,
                maxWidth = maxWidth,
                maxHeight = maxHeight
            )
            val response = apiService.getPhotoUri(request)
            if (response.success && response.data != null) {
                Result.success(response.data.photoUri)
            } else {
                val throwable = IllegalStateException(response.error?.userFacing ?: "Failed to fetch photo URI")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "PlacesRepositoryImpl.getResolvedPhotoUri",
                    extras = mapOf("photo_reference" to photoReference.take(80))
                )
                Result.failure(throwable)
            }
        } catch (e: Exception) {
            Timber.e(e, "Error fetching resolved photo URI")
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.getResolvedPhotoUri",
                extras = mapOf("photo_reference" to photoReference.take(80))
            )
            Result.failure(e)
        }
    }

    fun clearCache() {
        detailsCache.clear()
    }

    override suspend fun getEvents(
        city: String,
        start: Int?
    ): Result<List<com.mermela.nearby.domain.model.Event>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getEvents(city, start)
            if (response.showAds) _showAdsEvent.tryEmit(true)
            if (response.success && response.data != null) {
                val events = response.data.events.map { dto ->
                    com.mermela.nearby.domain.model.Event(
                        title = dto.title,
                        description = dto.description,
                        startDate = dto.startDate,
                        `when` = dto.`when`,
                        address = dto.address,
                        link = dto.link,
                        thumbnail = dto.thumbnail,
                        image = dto.image,
                        venueName = dto.venue?.name,
                        venueRating = dto.venue?.rating,
                        venueReviews = dto.venue?.reviews,
                        venueLink = dto.venue?.link,
                        ticketSources = dto.ticketInfo.map { ticket ->
                            com.mermela.nearby.domain.model.EventTicket(
                                source = ticket.source,
                                link = ticket.link,
                                linkType = ticket.linkType
                            )
                        }
                    )
                }
                Result.success(events)
            } else {
                val throwable = IllegalStateException(response.error?.userFacing ?: "Events fetch failed")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "PlacesRepositoryImpl.getEvents",
                    extras = mapOf("city" to city.take(80))
                )
                Result.failure(throwable)
            }
        } catch (e: HttpException) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.getEvents",
                extras = mapOf("city" to city.take(80))
            )
            Timber.e(e, "Error fetching events"); Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "Error fetching events")
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.getEvents",
                extras = mapOf("city" to city.take(80))
            )
            Result.failure(e)
        }
    }

    override suspend fun chatWithAi(
        placeId: String,
        message: String,
        history: List<com.mermela.nearby.domain.repository.AiChatMessage>
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val request = com.mermela.nearby.data.remote.dto.nearby.RemoteAiChatRequest(
                placeId = placeId,
                message = message,
                history = history.toRemoteList()
            )
            val response = apiService.chatAi(request)
            if (response.success && response.data != null) {
                Result.success(response.data.response)
            } else {
                if (response.error?.code == "PREMIUM_REQUIRED") {
                    Result.failure(PremiumRequiredException(response.error.message))
                } else {
                    val throwable = IllegalStateException(response.error?.userFacing ?: "AI chat failed")
                    crashReporter.recordHandledException(
                        throwable = throwable,
                        source = "PlacesRepositoryImpl.chatWithAi",
                        extras = mapOf("place_id" to placeId)
                    )
                    Result.failure(throwable)
                }
            }
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 403) {
                Result.failure(PremiumRequiredException())
            } else {
                Timber.e(e, "Error in AI chat")
                crashReporter.recordHandledException(
                    throwable = e,
                    source = "PlacesRepositoryImpl.chatWithAi",
                    extras = mapOf("place_id" to placeId)
                )
                Result.failure(e)
            }
        } catch (e: Exception) {
            Timber.e(e, "Error in AI chat")
            crashReporter.recordHandledException(
                throwable = e,
                source = "PlacesRepositoryImpl.chatWithAi",
                extras = mapOf("place_id" to placeId)
            )
            Result.failure(e)
        }
    }
}
