package com.mermela.nearby.domain.model

import kotlinx.serialization.json.JsonObject

/**
 * Domain model for a place from the native maps search response.
 */
data class MapsPlace(
    val position: Int? = null,
    val title: String,
    val placeId: String? = null,
    val dataId: String? = null,
    val dataCid: String? = null,
    val latitude: Double,
    val longitude: Double,
    val rating: Double? = null,
    val reviewCount: Int? = null,
    val price: String? = null,
    val type: String? = null,
    val types: List<String> = emptyList(),
    val address: String? = null,
    val openState: String? = null,
    val hours: String? = null,
    val operatingHours: Map<String, String>? = null,
    val phone: String? = null,
    val website: String? = null,
    val description: String? = null,
    val thumbnail: String? = null,
    val extensions: List<Map<String, List<String>>>? = null,
    val serviceOptions: Map<String, Boolean>? = null,
    val userReview: String? = null,
    val isSaved: Boolean = false
) {
    val formattedRating: String
        get() = rating?.let { String.format("%.1f", it) } ?: "N/A"

    val isOpen: Boolean?
        get() = openState?.let { it.contains("Açık", ignoreCase = true) || it.contains("Open", ignoreCase = true) }

    val highlightTags: List<String>
        get() = extensions?.flatMap { it.values.flatten() }?.take(5) ?: emptyList()
}

/**
 * Domain model for a full place detail from the native maps response.
 */
data class MapsPlaceDetail(
    val title: String,
    val placeId: String? = null,
    val dataId: String? = null,
    val dataCid: String? = null,
    val latitude: Double,
    val longitude: Double,
    val thumbnail: String? = null,
    val rating: Double? = null,
    val reviewCount: Int? = null,
    val ratingSummary: List<RatingSummary> = emptyList(),
    val price: String? = null,
    val priceDistribution: List<PriceDistribution> = emptyList(),
    val types: List<String> = emptyList(),
    val description: String? = null,
    val menuLink: String? = null,
    val menuSource: String? = null,
    val extensions: List<Map<String, List<String>>> = emptyList(),
    val serviceOptions: Map<String, Boolean> = emptyMap(),
    val address: String? = null,
    val website: String? = null,
    val phone: String? = null,
    val openState: String? = null,
    val plusCode: String? = null,
    val weeklyHours: List<Pair<String, String>> = emptyList(),
    val imageCategories: List<PlaceImageCategory> = emptyList(),
    val inlineReviews: List<InlineReview> = emptyList(),
    val peopleAlsoSearch: List<PeopleAlsoSearchGroup> = emptyList(),
    val popularTimes: PopularTimesData? = null,
    val isSaved: Boolean = false
) {
    val formattedRating: String
        get() = rating?.let { String.format("%.1f", it) } ?: "N/A"

    val isOpen: Boolean?
        get() = openState?.let { it.contains("Açık", ignoreCase = true) || it.contains("Open", ignoreCase = true) }

    val allExtensionTags: Map<String, List<String>>
        get() = extensions.flatMap { it.entries }.associate { it.key to it.value }
}

data class RatingSummary(val stars: Int, val amount: Int)

data class PriceDistribution(
    val price: String,
    val percentage: Double,
    val reportedCount: Int
)

data class PlaceImageCategory(
    val title: String,
    val thumbnail: String? = null
)

data class InlineReview(
    val username: String,
    val rating: Int? = null,
    val contributorId: String? = null,
    val reviewCount: Int? = null,
    val photoCount: Int? = null,
    val userThumbnail: String? = null,
    val description: String? = null,
    val date: String? = null,
    val images: List<String> = emptyList()
)

data class PopularTimesData(
    val currentDay: String? = null,
    val liveInfo: String? = null,
    val timeSpent: String? = null,
    val graphResults: Map<String, List<BusynessEntry>> = emptyMap()
)

data class BusynessEntry(val time: String, val score: Int)

data class PeopleAlsoSearchGroup(
    val searchTerm: String,
    val places: List<MapsPlace> = emptyList()
)

// ==================== Maps Reviews ====================

data class MapsReviewsResult(
    val placeTitle: String? = null,
    val placeAddress: String? = null,
    val placeRating: Double? = null,
    val placeReviewCount: Int? = null,
    val placeType: String? = null,
    val topics: List<ReviewTopic> = emptyList(),
    val reviews: List<MapsReview> = emptyList(),
    val nextPageToken: String? = null
)

data class ReviewTopic(
    val keyword: String,
    val mentions: Int,
    val id: String? = null
)

data class MapsReview(
    val position: Int? = null,
    val link: String? = null,
    val rating: Double? = null,
    val date: String? = null,
    val isoDate: String? = null,
    val images: List<String> = emptyList(),
    val reviewId: String? = null,
    val userName: String? = null,
    val userLink: String? = null,
    val userContributorId: String? = null,
    val userThumbnail: String? = null,
    val isLocalGuide: Boolean = false,
    val userReviewCount: Int? = null,
    val userPhotoCount: Int? = null,
    val snippet: String? = null,
    val extractedSnippetOriginal: String? = null,
    val extractedSnippetTranslated: String? = null,
    val details: JsonObject? = null,
    val likes: Int? = null,
    val ownerResponseDate: String? = null,
    val ownerResponseSnippet: String? = null
)

// ==================== Maps Photos ====================

data class MapsPhotosResult(
    val categories: List<PhotoCategory> = emptyList(),
    val photos: List<MapsPhoto> = emptyList(),
    val nextPageToken: String? = null
)

data class PhotoCategory(val title: String, val id: String? = null)

data class MapsPhoto(
    val thumbnail: String? = null,
    val fullImage: String? = null,
    val video: String? = null
)

// ==================== Maps Autocomplete ====================

data class MapsAutocompleteSuggestion(
    val value: String,
    val type: String,
    val subtext: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val dataId: String? = null
)

// ==================== Maps Directions ====================

data class MapsDirectionsResult(
    val placesInfo: List<DirectionPlaceInfo> = emptyList(),
    val directions: List<MapsDirection> = emptyList()
)

data class DirectionPlaceInfo(
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class MapsDirection(
    val travelMode: String? = null,
    val via: String? = null,
    val formattedDistance: String? = null,
    val formattedDuration: String? = null,
    val typicalDurationRange: String? = null,
    val extensions: List<String> = emptyList(),
    val icon: String? = null,
    val trips: List<MapsTrip> = emptyList()
)

data class MapsTrip(
    val travelMode: String? = null,
    val formattedDistance: String? = null,
    val formattedDuration: String? = null,
    val details: List<MapsTripDetail> = emptyList()
)

data class MapsTripDetail(
    val title: String? = null,
    val action: String? = null,
    val formattedDistance: String? = null,
    val formattedDuration: String? = null,
    val geoPhoto: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val icon: String? = null
)
