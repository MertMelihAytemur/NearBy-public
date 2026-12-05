package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

// ==================== Shared ====================

@Serializable
data class MapsCoordinatesDto(
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null
)

@Serializable
data class MapsPaginationDto(
    @SerialName("next") val next: String? = null,
    @SerialName("next_page_token") val nextPageToken: String? = null
)

// ==================== Google Maps Search Response ====================

@Serializable
data class RemoteMapsSearchResponse(
    @SerialName("local_results") val localResults: List<RemoteMapsLocalResult>? = null,
    @SerialName("pagination") val pagination: MapsPaginationDto? = null
)

@Serializable
data class RemoteMapsLocalResult(
    @SerialName("position") val position: Int? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("place_id") val placeId: String? = null,
    @SerialName("data_id") val dataId: String? = null,
    @SerialName("data_cid") val dataCid: String? = null,
    @SerialName("reviews_link") val reviewsLink: String? = null,
    @SerialName("photos_link") val photosLink: String? = null,
    @SerialName("gps_coordinates") val gpsCoordinates: MapsCoordinatesDto? = null,
    @SerialName("place_id_search") val placeIdSearch: String? = null,
    @SerialName("provider_id") val providerId: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviews") val reviews: Int? = null,
    @SerialName("price") val price: String? = null,
    @SerialName("extracted_price") val extractedPrice: Int? = null,
    @SerialName("type") val type: kotlinx.serialization.json.JsonElement? = null,
    @SerialName("types") val types: List<String>? = null,
    @SerialName("type_id") val typeId: String? = null,
    @SerialName("type_ids") val typeIds: List<String>? = null,
    @SerialName("address") val address: String? = null,
    @SerialName("open_state") val openState: String? = null,
    @SerialName("hours") val hours: String? = null,
    @SerialName("operating_hours") val operatingHours: Map<String, String>? = null,
    @SerialName("phone") val phone: String? = null,
    @SerialName("website") val website: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("extensions") val extensions: List<Map<String, List<String>>>? = null,
    @SerialName("service_options") val serviceOptions: Map<String, Boolean>? = null,
    @SerialName("user_review") val userReview: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null,
    @SerialName("source_thumbnail") val sourceThumbnail: String? = null
)

// ==================== Google Maps Place Detail ====================

@Serializable
data class RemoteMapsPlaceResult(
    @SerialName("title") val title: String? = null,
    @SerialName("place_id") val placeId: String? = null,
    @SerialName("data_id") val dataId: String? = null,
    @SerialName("data_cid") val dataCid: String? = null,
    @SerialName("reviews_link") val reviewsLink: String? = null,
    @SerialName("photos_link") val photosLink: String? = null,
    @SerialName("gps_coordinates") val gpsCoordinates: MapsCoordinatesDto? = null,
    @SerialName("place_id_search") val placeIdSearch: String? = null,
    @SerialName("provider_id") val providerId: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null,
    @SerialName("source_thumbnail") val sourceThumbnail: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviews") val reviews: Int? = null,
    @SerialName("rating_summary") val ratingSummary: List<RemoteRatingSummary>? = null,
    @SerialName("price") val price: String? = null,
    @SerialName("price_details") val priceDetails: RemotePriceDetails? = null,
    @SerialName("type") val type: List<String>? = null,
    @SerialName("type_ids") val typeIds: List<String>? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("menu") val menu: RemoteMenu? = null,
    @SerialName("extensions") val extensions: List<Map<String, List<String>>>? = null,
    @SerialName("unsupported_extensions") val unsupportedExtensions: List<Map<String, List<String>>>? = null,
    @SerialName("service_options") val serviceOptions: Map<String, Boolean>? = null,
    @SerialName("address") val address: String? = null,
    @SerialName("website") val website: String? = null,
    @SerialName("phone") val phone: String? = null,
    @SerialName("open_state") val openState: String? = null,
    @SerialName("plus_code") val plusCode: String? = null,
    @SerialName("hours") val hours: List<Map<String, String>>? = null,
    @SerialName("images") val images: List<RemotePlaceImage>? = null,
    @SerialName("user_reviews") val userReviews: RemoteUserReviews? = null,
    @SerialName("people_also_search_for") val peopleAlsoSearchFor: List<RemotePeopleAlsoSearch>? = null,
    @SerialName("popular_times") val popularTimes: RemotePopularTimes? = null
)

@Serializable
data class RemotePlaceImage(
    @SerialName("title") val title: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null,
    @SerialName("source_thumbnail") val sourceThumbnail: String? = null
)

@Serializable
data class RemoteRatingSummary(
    @SerialName("stars") val stars: Int,
    @SerialName("amount") val amount: Int
)

@Serializable
data class RemotePriceDetails(
    @SerialName("distribution") val distribution: List<RemotePriceDistribution>? = null
)

@Serializable
data class RemotePriceDistribution(
    @SerialName("price") val price: String? = null,
    @SerialName("percentage") val percentage: Double? = null,
    @SerialName("reported_count") val reportedCount: Int? = null
)

@Serializable
data class RemoteMenu(
    @SerialName("link") val link: String? = null,
    @SerialName("source") val source: String? = null
)

@Serializable
data class RemoteUserReviews(
    @SerialName("most_relevant") val mostRelevant: List<RemoteInlineUserReview>? = null
)

@Serializable
data class RemoteInlineUserReview(
    @SerialName("username") val username: String? = null,
    @SerialName("rating") val rating: Int? = null,
    @SerialName("contributor_id") val contributorId: String? = null,
    @SerialName("user_review_count") val userReviewCount: Int? = null,
    @SerialName("user_photo_count") val userPhotoCount: Int? = null,
    @SerialName("user_thumbnail") val userThumbnail: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("images") val images: List<JsonObject>? = null
)

@Serializable
data class RemotePopularTimes(
    @SerialName("current_day") val currentDay: String? = null,
    @SerialName("live_hash") val liveHash: RemoteLiveHash? = null,
    @SerialName("graph_results") val graphResults: Map<String, List<RemoteBusynessEntry>>? = null
)

@Serializable
data class RemoteLiveHash(
    @SerialName("info") val info: String? = null,
    @SerialName("time_spent") val timeSpent: String? = null
)

@Serializable
data class RemoteBusynessEntry(
    @SerialName("time") val time: String? = null,
    @SerialName("busyness_score") val busynessScore: Int? = null
)

@Serializable
data class RemotePeopleAlsoSearch(
    @SerialName("search_term") val searchTerm: String? = null,
    @SerialName("local_results") val localResults: List<RemoteMapsLocalResult>? = null
)

// ==================== Google Maps Reviews ====================

@Serializable
data class RemoteMapsReviewsResponse(
    @SerialName("place_info") val placeInfo: RemoteReviewPlaceInfo? = null,
    @SerialName("topics") val topics: List<RemoteReviewTopic>? = null,
    @SerialName("reviews") val reviews: List<RemoteMapsReview>? = null,
    @SerialName("pagination") val pagination: MapsPaginationDto? = null
)

@Serializable
data class RemoteReviewPlaceInfo(
    @SerialName("title") val title: String? = null,
    @SerialName("address") val address: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviews") val reviews: Int? = null,
    @SerialName("type") val type: String? = null
)

@Serializable
data class RemoteReviewTopic(
    @SerialName("keyword") val keyword: String? = null,
    @SerialName("mentions") val mentions: Int? = null,
    @SerialName("id") val id: String? = null
)

@Serializable
data class RemoteMapsReview(
    @SerialName("position") val position: Int? = null,
    @SerialName("link") val link: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("iso_date") val isoDate: String? = null,
    @SerialName("iso_date_of_last_edit") val isoDateOfLastEdit: String? = null,
    @SerialName("images") val images: List<String>? = null,
    @SerialName("source") val source: String? = null,
    @SerialName("review_id") val reviewId: String? = null,
    @SerialName("user") val user: RemoteMapsReviewUser? = null,
    @SerialName("snippet") val snippet: String? = null,
    @SerialName("extracted_snippet") val extractedSnippet: RemoteExtractedSnippet? = null,
    @SerialName("details") val details: JsonObject? = null,
    @SerialName("likes") val likes: Int? = null,
    @SerialName("response") val response: RemoteOwnerResponse? = null
)

@Serializable
data class RemoteMapsReviewUser(
    @SerialName("name") val name: String? = null,
    @SerialName("link") val link: String? = null,
    @SerialName("contributor_id") val contributorId: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null,
    @SerialName("local_guide") val localGuide: Boolean? = null,
    @SerialName("reviews") val reviews: Int? = null,
    @SerialName("photos") val photos: Int? = null
)

@Serializable
data class RemoteExtractedSnippet(
    @SerialName("original") val original: String? = null,
    @SerialName("translated") val translated: String? = null
)

@Serializable
data class RemoteOwnerResponse(
    @SerialName("date") val date: String? = null,
    @SerialName("snippet") val snippet: String? = null
)

// ==================== Google Maps Photos ====================

@Serializable
data class RemoteMapsPhotosResponse(
    @SerialName("categories") val categories: List<RemotePhotoCategory>? = null,
    @SerialName("photos") val photos: List<RemoteMapsPhoto>? = null,
    @SerialName("pagination") val pagination: MapsPaginationDto? = null
)

@Serializable
data class RemotePhotoCategory(
    @SerialName("title") val title: String? = null,
    @SerialName("id") val id: String? = null
)

@Serializable
data class RemoteMapsPhoto(
    @SerialName("thumbnail") val thumbnail: String? = null,
    @SerialName("image") val image: String? = null,
    @SerialName("video") val video: String? = null,
    @SerialName("photo_meta_source_link") val photoMetaSourceLink: String? = null
)

// ==================== Google Maps Autocomplete ====================

@Serializable
data class RemoteMapsAutocompleteResponse(
    @SerialName("suggestions") val suggestions: List<RemoteMapsAutocompleteSuggestion>? = null
)

@Serializable
data class RemoteMapsAutocompleteSuggestion(
    @SerialName("value") val value: String? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("subtext") val subtext: String? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("data_id") val dataId: String? = null,
    @SerialName("source_link") val sourceLink: String? = null,
    @SerialName("maps_source_link") val mapsSourceLink: String? = null,
    @SerialName("reviews_source_link") val reviewsSourceLink: String? = null,
    @SerialName("photos_source_link") val photosSourceLink: String? = null
)

// ==================== Google Maps Directions ====================

@Serializable
data class RemoteMapsDirectionsResponse(
    @SerialName("places_info") val placesInfo: List<RemoteDirectionPlaceInfo>? = null,
    @SerialName("directions") val directions: List<RemoteMapsDirection>? = null
)

@Serializable
data class RemoteDirectionPlaceInfo(
    @SerialName("address") val address: String? = null,
    @SerialName("data_id") val dataId: String? = null,
    @SerialName("gps_coordinates") val gpsCoordinates: MapsCoordinatesDto? = null
)

@Serializable
data class RemoteMapsDirection(
    @SerialName("travel_mode") val travelMode: String? = null,
    @SerialName("via") val via: String? = null,
    @SerialName("distance") val distance: Int? = null,
    @SerialName("duration") val duration: Int? = null,
    @SerialName("typical_duration_range") val typicalDurationRange: String? = null,
    @SerialName("formatted_distance") val formattedDistance: String? = null,
    @SerialName("formatted_duration") val formattedDuration: String? = null,
    @SerialName("extensions") val extensions: List<String>? = null,
    @SerialName("icon") val icon: String? = null,
    @SerialName("trips") val trips: List<RemoteMapsTrip>? = null
)

@Serializable
data class RemoteMapsTrip(
    @SerialName("travel_mode") val travelMode: String? = null,
    @SerialName("distance") val distance: Int? = null,
    @SerialName("duration") val duration: Int? = null,
    @SerialName("formatted_distance") val formattedDistance: String? = null,
    @SerialName("formatted_duration") val formattedDuration: String? = null,
    @SerialName("details") val details: List<RemoteMapsTripDetail>? = null
)

@Serializable
data class RemoteMapsTripDetail(
    @SerialName("title") val title: String? = null,
    @SerialName("action") val action: String? = null,
    @SerialName("distance") val distance: Int? = null,
    @SerialName("duration") val duration: Int? = null,
    @SerialName("formatted_distance") val formattedDistance: String? = null,
    @SerialName("formatted_duration") val formattedDuration: String? = null,
    @SerialName("geo_photo") val geoPhoto: String? = null,
    @SerialName("gps_coordinates") val gpsCoordinates: MapsCoordinatesDto? = null,
    @SerialName("icon") val icon: String? = null,
    @SerialName("extensions") val extensions: List<String>? = null
)
