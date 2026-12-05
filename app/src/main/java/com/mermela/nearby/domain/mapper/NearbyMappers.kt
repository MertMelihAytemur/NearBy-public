package com.mermela.nearby.domain.mapper

import com.mermela.nearby.data.remote.dto.nearby.*
import com.mermela.nearby.domain.model.*
import com.mermela.nearby.domain.repository.AiChatMessage
import com.mermela.nearby.domain.repository.AutocompletePrediction
import com.mermela.nearby.domain.repository.RouteLeg
import com.mermela.nearby.domain.repository.RouteResult

/**
 * Mappers for backend DTOs to domain models.
 */

fun NearbyLatLng.toDomain(): LatLng = LatLng(latitude, longitude)
fun LatLng.toRemote(): NearbyLatLng = NearbyLatLng(latitude, longitude)

fun NearbyBusinessStatus.toDomain(): BusinessStatus = when (this) {
    NearbyBusinessStatus.OPERATIONAL -> BusinessStatus.OPERATIONAL
    NearbyBusinessStatus.CLOSED_TEMPORARILY -> BusinessStatus.CLOSED_TEMPORARILY
    NearbyBusinessStatus.CLOSED_PERMANENTLY -> BusinessStatus.CLOSED_PERMANENTLY
    NearbyBusinessStatus.UNKNOWN -> BusinessStatus.UNKNOWN
}

fun NearbyPlaceConfidence.toDomain(): PlaceConfidence = when (this) {
    NearbyPlaceConfidence.VERIFIED -> PlaceConfidence.VERIFIED
    NearbyPlaceConfidence.AI_SUGGESTED -> PlaceConfidence.AI_SUGGESTED
    NearbyPlaceConfidence.FALLBACK -> PlaceConfidence.FALLBACK
}

fun NearbyReviewDto.toDomain(): Review = Review(
    authorName = authorName,
    rating = rating,
    text = text,
    relativeTimeDescription = relativeTimeDescription,
    profilePhotoUrl = profilePhotoUrl
)

fun NearbyPlaceDto.toDomain(): Place = Place(
    placeId = placeId,
    name = name,
    latitude = latitude,
    longitude = longitude,
    address = address,
    rating = rating,
    userRatingsTotal = userRatingsTotal,
    isOpenNow = isOpenNow,
    openingHoursText = openingHoursText,
    photoReferences = photoReferences,
    photoUrls = photoUrls,
    phone = phone,
    website = website,
    types = types,
    priceLevel = priceLevel,
    iconUrl = iconUrl,
    businessStatus = businessStatus?.toDomain(),
    reviews = reviews.map { it.toDomain() },
    allowsDogs = allowsDogs,
    hasRestroom = hasRestroom,
    wheelchairAccessible = wheelchairAccessible,
    servesVegetarianFood = servesVegetarianFood,
    outdoorSeating = outdoorSeating,
    goodForChildren = goodForChildren,
    isSaved = isSaved,
    tripadvisorRating = tripadvisorRating,
    tripadvisorReviewCount = tripadvisorReviewCount,
    tripadvisorRanking = tripadvisorRanking,
    tripadvisorCuisines = tripadvisorCuisines,
    tripadvisorMealTypes = tripadvisorMealTypes,
    tripadvisorDiningOptions = tripadvisorDiningOptions,
    tripadvisorImages = tripadvisorImages,
    tripadvisorReviewHighlights = tripadvisorReviewHighlights.map {
        TripadvisorReviewHighlight(
            category = it.category,
            score = it.score,
            summary = it.summary,
            quotes = it.quotes
        )
    },
    tripadvisorTopReviews = tripadvisorTopReviews.map {
        TripadvisorReview(
            title = it.title,
            snippet = it.snippet,
            rating = it.rating,
            date = it.date,
            author = it.author
        )
    },
    tripadvisorNearbyRestaurants = tripadvisorNearbyRestaurants.map {
        TripadvisorNearbyItem(
            title = it.title,
            placeId = it.placeId,
            rating = it.rating,
            reviewsCount = it.reviewsCount,
            distance = it.distance,
            thumbnail = it.thumbnail
        )
    },
    tripadvisorNearbyAttractions = tripadvisorNearbyAttractions.map {
        TripadvisorNearbyItem(
            title = it.title,
            placeId = it.placeId,
            rating = it.rating,
            reviewsCount = it.reviewsCount,
            distance = it.distance,
            thumbnail = it.thumbnail
        )
    },
    confidence = confidence.toDomain()
)

fun List<NearbyPlaceDto>.toDomainFromRemote(): List<Place> = map { it.toDomain() }

fun RemoteAutocompletePrediction.toDomain(): AutocompletePrediction = AutocompletePrediction(
    placeId = placeId,
    primaryText = primaryText,
    secondaryText = secondaryText,
    fullText = fullText,
    types = types,
    latitude = latitude,
    longitude = longitude
)

fun List<RemoteAutocompletePrediction>.toDomainPredictions(): List<AutocompletePrediction> = 
    map { it.toDomain() }

fun RemoteRouteResult.toDomain(): RouteResult = RouteResult(
    polylinePoints = polylinePoints.map { it.toDomain() },
    totalDistanceMeters = totalDistanceMeters,
    totalDurationSeconds = totalDurationSeconds,
    legs = legs.map { it.toDomain() }
)

fun RemoteRouteLeg.toDomain(): RouteLeg = RouteLeg(
    distanceMeters = distanceMeters,
    durationSeconds = durationSeconds,
    endAddress = endAddress
)

fun RemoteSavedPlaceResponse.toDomain(): SavedPlace = SavedPlace(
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

fun List<RemoteSavedPlaceResponse>.toDomainSavedList(): List<SavedPlace> = map { it.toDomain() }

fun SavedPlace.toSaveRequest(): RemoteSavePlaceRequest = RemoteSavePlaceRequest(
    placeId = placeId,
    name = name,
    address = address,
    latitude = latitude,
    longitude = longitude,
    rating = rating,
    photoReference = photoReferences.firstOrNull(),
    note = note
)

fun AiChatMessage.toRemote(): RemoteChatMessage = RemoteChatMessage(
    role = role,
    content = content
)

fun List<AiChatMessage>.toRemoteList(): List<RemoteChatMessage> =
    map { it.toRemote() }
