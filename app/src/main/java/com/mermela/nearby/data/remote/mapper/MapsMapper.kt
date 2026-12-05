package com.mermela.nearby.data.remote.mapper

import com.mermela.nearby.data.remote.dto.nearby.*
import com.mermela.nearby.domain.model.*
import kotlinx.serialization.json.contentOrNull

// ==================== Search Result Mapping ====================

fun RemoteMapsLocalResult.toDomain(): MapsPlace = MapsPlace(
    position = position,
    title = title ?: "",
    placeId = placeId,
    dataId = dataId,
    dataCid = dataCid,
    latitude = gpsCoordinates?.latitude ?: 0.0,
    longitude = gpsCoordinates?.longitude ?: 0.0,
    rating = rating,
    reviewCount = reviews,
    price = price,
    type = type?.let {
        if (it is kotlinx.serialization.json.JsonArray) {
            it.firstOrNull()?.let { element -> 
                if (element is kotlinx.serialization.json.JsonPrimitive) element.contentOrNull else null
            }
        } else if (it is kotlinx.serialization.json.JsonPrimitive) {
            it.contentOrNull
        } else null
    },
    types = types ?: emptyList(),
    address = address,
    openState = openState,
    hours = hours,
    operatingHours = operatingHours,
    phone = phone,
    website = website,
    description = description,
    thumbnail = thumbnail,
    extensions = extensions,
    serviceOptions = serviceOptions,
    userReview = userReview
)

fun RemoteMapsSearchResponse.toDomain(): List<MapsPlace> =
    localResults?.map { it.toDomain() } ?: emptyList()

// ==================== Place Detail Mapping ====================

fun RemoteMapsPlaceResult.toDomain(): MapsPlaceDetail = MapsPlaceDetail(
    title = title ?: "",
    placeId = placeId,
    dataId = dataId,
    dataCid = dataCid,
    latitude = gpsCoordinates?.latitude ?: 0.0,
    longitude = gpsCoordinates?.longitude ?: 0.0,
    thumbnail = thumbnail,
    rating = rating,
    reviewCount = reviews,
    ratingSummary = ratingSummary?.map { RatingSummary(it.stars, it.amount) } ?: emptyList(),
    price = price,
    priceDistribution = priceDetails?.distribution?.map {
        PriceDistribution(
            price = it.price ?: "",
            percentage = it.percentage ?: 0.0,
            reportedCount = it.reportedCount ?: 0
        )
    } ?: emptyList(),
    types = type ?: emptyList(),
    description = description,
    menuLink = menu?.link,
    menuSource = menu?.source,
    extensions = extensions ?: emptyList(),
    serviceOptions = serviceOptions ?: emptyMap(),
    address = address,
    website = website,
    phone = phone,
    openState = openState,
    plusCode = plusCode,
    weeklyHours = hours?.flatMap { map -> map.entries.map { it.key to it.value } } ?: emptyList(),
    imageCategories = images?.map { PlaceImageCategory(it.title ?: "", it.thumbnail) } ?: emptyList(),
    inlineReviews = userReviews?.mostRelevant?.map { it.toDomain() } ?: emptyList(),
    peopleAlsoSearch = peopleAlsoSearchFor?.map { it.toDomain() } ?: emptyList(),
    popularTimes = popularTimes?.toDomain()
)

private fun RemoteInlineUserReview.toDomain(): InlineReview = InlineReview(
    username = username ?: "",
    rating = rating,
    contributorId = contributorId,
    reviewCount = userReviewCount,
    photoCount = userPhotoCount,
    userThumbnail = userThumbnail,
    description = description,
    date = date,
    images = emptyList() // Unused, avoid JsonObject parsing issues
)

private fun RemotePopularTimes.toDomain(): PopularTimesData = PopularTimesData(
    currentDay = currentDay,
    liveInfo = liveHash?.info,
    timeSpent = liveHash?.timeSpent,
    graphResults = graphResults?.mapValues { (_, entries) ->
        entries.map { BusynessEntry(it.time ?: "", it.busynessScore ?: 0) }
    } ?: emptyMap()
)

private fun RemotePeopleAlsoSearch.toDomain(): PeopleAlsoSearchGroup = PeopleAlsoSearchGroup(
    searchTerm = searchTerm ?: "",
    places = localResults?.map { it.toDomain() } ?: emptyList()
)

// ==================== Reviews Mapping ====================

fun RemoteMapsReviewsResponse.toDomain(): MapsReviewsResult = MapsReviewsResult(
    placeTitle = placeInfo?.title,
    placeAddress = placeInfo?.address,
    placeRating = placeInfo?.rating,
    placeReviewCount = placeInfo?.reviews,
    placeType = placeInfo?.type,
    topics = topics?.map { ReviewTopic(it.keyword ?: "", it.mentions ?: 0, it.id) } ?: emptyList(),
    reviews = reviews?.map { it.toDomain() } ?: emptyList(),
    nextPageToken = pagination?.nextPageToken
)

private fun RemoteMapsReview.toDomain(): MapsReview = MapsReview(
    position = position,
    link = link,
    rating = rating,
    date = date,
    isoDate = isoDate,
    images = images ?: emptyList(),
    reviewId = reviewId,
    userName = user?.name,
    userLink = user?.link,
    userContributorId = user?.contributorId,
    userThumbnail = user?.thumbnail,
    isLocalGuide = user?.localGuide ?: false,
    userReviewCount = user?.reviews,
    userPhotoCount = user?.photos,
    snippet = snippet,
    extractedSnippetOriginal = extractedSnippet?.original,
    extractedSnippetTranslated = extractedSnippet?.translated,
    details = details,
    likes = likes,
    ownerResponseDate = response?.date,
    ownerResponseSnippet = response?.snippet
)

// ==================== Photos Mapping ====================

fun RemoteMapsPhotosResponse.toDomain(): MapsPhotosResult = MapsPhotosResult(
    categories = categories?.map { PhotoCategory(it.title ?: "", it.id) } ?: emptyList(),
    photos = photos?.map {
        MapsPhoto(thumbnail = it.thumbnail, fullImage = it.image, video = it.video)
    } ?: emptyList(),
    nextPageToken = pagination?.nextPageToken
)

// ==================== Autocomplete Mapping ====================

fun RemoteMapsAutocompleteResponse.toDomain(): List<MapsAutocompleteSuggestion> =
    suggestions?.map {
        MapsAutocompleteSuggestion(
            value = it.value ?: "",
            type = it.type ?: "keyword",
            subtext = it.subtext,
            latitude = it.latitude,
            longitude = it.longitude,
            dataId = it.dataId
        )
    } ?: emptyList()

// ==================== Directions Mapping ====================

fun RemoteMapsDirectionsResponse.toDomain(): MapsDirectionsResult = MapsDirectionsResult(
    placesInfo = placesInfo?.map {
        DirectionPlaceInfo(
            address = it.address,
            latitude = it.gpsCoordinates?.latitude,
            longitude = it.gpsCoordinates?.longitude
        )
    } ?: emptyList(),
    directions = directions?.map { it.toDomain() } ?: emptyList()
)

private fun RemoteMapsDirection.toDomain(): MapsDirection = MapsDirection(
    travelMode = travelMode,
    via = via,
    formattedDistance = formattedDistance,
    formattedDuration = formattedDuration,
    typicalDurationRange = typicalDurationRange,
    extensions = extensions ?: emptyList(),
    icon = icon,
    trips = trips?.map { it.toDomain() } ?: emptyList()
)

private fun RemoteMapsTrip.toDomain(): MapsTrip = MapsTrip(
    travelMode = travelMode,
    formattedDistance = formattedDistance,
    formattedDuration = formattedDuration,
    details = details?.map { it.toDomain() } ?: emptyList()
)

private fun RemoteMapsTripDetail.toDomain(): MapsTripDetail = MapsTripDetail(
    title = title,
    action = action,
    formattedDistance = formattedDistance,
    formattedDuration = formattedDuration,
    geoPhoto = geoPhoto,
    latitude = gpsCoordinates?.latitude,
    longitude = gpsCoordinates?.longitude,
    icon = icon
)
