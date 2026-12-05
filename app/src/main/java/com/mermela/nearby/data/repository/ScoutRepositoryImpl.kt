package com.mermela.nearby.data.repository

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.core.crash.apiFailure
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.RemoteCreateScoutChatBoxRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatActivityStep
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatBlock
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatFlight
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatHotel
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatMessageRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatReference
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutPlace
import com.mermela.nearby.data.remote.dto.nearby.RemoteScoutSearchRequest
import com.mermela.nearby.data.remote.dto.nearby.RemoteUpdateScoutChatBoxRequest
import com.mermela.nearby.data.remote.sse.ScoutSseEvent
import com.mermela.nearby.data.remote.sse.parseScoutSse
import com.mermela.nearby.domain.model.ScoutChatBlock
import com.mermela.nearby.domain.model.ScoutChatBox
import com.mermela.nearby.domain.model.ScoutChatActivityStep
import com.mermela.nearby.domain.model.ScoutChatFlight
import com.mermela.nearby.domain.model.ScoutChatHotel
import com.mermela.nearby.domain.model.ScoutChatHistoryResponse
import com.mermela.nearby.domain.model.ScoutChatMessage
import com.mermela.nearby.domain.model.ScoutChatRecommendation
import com.mermela.nearby.domain.model.ScoutChatReference
import com.mermela.nearby.domain.model.ScoutChatRequest
import com.mermela.nearby.domain.model.ScoutChatResponse
import com.mermela.nearby.domain.model.ScoutChatStreamEvent
import com.mermela.nearby.domain.model.ScoutPlace
import com.mermela.nearby.domain.model.ScoutPlaceDetail
import com.mermela.nearby.domain.model.ScoutSearchResponse
import com.mermela.nearby.domain.model.TripadvisorReviewHighlight
import com.mermela.nearby.domain.model.TripadvisorReview
import com.mermela.nearby.domain.model.TripadvisorNearbyItem
import com.mermela.nearby.domain.repository.ScoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import javax.inject.Inject

class ScoutRepositoryImpl @Inject constructor(
    private val api: NearbyApiService,
    private val crashReporter: CrashReporter,
    private val json: Json,
) : ScoutRepository {

    override suspend fun getChatBoxes(): Result<List<ScoutChatBox>> {
        return try {
            val response = api.getScoutChatBoxes()
            if (response.success && response.data != null) {
                Result.success(response.data.items.map { it.toDomainChatBox() })
            } else {
                val throwable = apiFailure(response.error?.userFacing ?: "Unknown API error")
                crashReporter.recordHandledException(throwable, "ScoutRepositoryImpl.getChatBoxes")
                Result.failure(throwable)
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(e, "ScoutRepositoryImpl.getChatBoxes")
            Result.failure(e)
        }
    }

    override suspend fun createChatBox(title: String?): Result<ScoutChatBox> {
        return try {
            val response = api.createScoutChatBox(RemoteCreateScoutChatBoxRequest(title = title))
            if (response.success && response.data != null) {
                Result.success(response.data.toDomainChatBox())
            } else {
                val throwable = apiFailure(response.error?.userFacing ?: "Unknown API error")
                crashReporter.recordHandledException(throwable, "ScoutRepositoryImpl.createChatBox")
                Result.failure(throwable)
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(e, "ScoutRepositoryImpl.createChatBox")
            Result.failure(e)
        }
    }

    override suspend fun getChatHistory(chatBoxId: String): Result<ScoutChatHistoryResponse> {
        return try {
            val response = api.getScoutChatHistory(chatBoxId)
            if (response.success && response.data != null) {
                Result.success(
                    ScoutChatHistoryResponse(
                        chatBox = response.data.chatBox.toDomainChatBox(),
                        messages = response.data.messages.map { it.toDomainChatMessage() }
                    )
                )
            } else {
                val throwable = apiFailure(response.error?.userFacing ?: "Unknown API error")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "ScoutRepositoryImpl.getChatHistory",
                    extras = mapOf("chat_box_id" to chatBoxId)
                )
                Result.failure(throwable)
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "ScoutRepositoryImpl.getChatHistory",
                extras = mapOf("chat_box_id" to chatBoxId)
            )
            Result.failure(e)
        }
    }

    override suspend fun updateChatBox(chatBoxId: String, title: String): Result<ScoutChatBox> {
        return try {
            val response = api.updateScoutChatBox(chatBoxId, RemoteUpdateScoutChatBoxRequest(title))
            if (response.success && response.data != null) {
                Result.success(response.data.toDomainChatBox())
            } else {
                val throwable = apiFailure(response.error?.userFacing ?: "Unknown API error")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "ScoutRepositoryImpl.updateChatBox",
                    extras = mapOf("chat_box_id" to chatBoxId)
                )
                Result.failure(throwable)
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "ScoutRepositoryImpl.updateChatBox",
                extras = mapOf("chat_box_id" to chatBoxId)
            )
            Result.failure(e)
        }
    }

    override suspend fun deleteChatBox(chatBoxId: String): Result<Boolean> {
        return try {
            val response = api.deleteScoutChatBox(chatBoxId)
            if (response.success && response.data != null) {
                Result.success(response.data.deleted)
            } else {
                val throwable = apiFailure(response.error?.userFacing ?: "Unknown API error")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "ScoutRepositoryImpl.deleteChatBox",
                    extras = mapOf("chat_box_id" to chatBoxId)
                )
                Result.failure(throwable)
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "ScoutRepositoryImpl.deleteChatBox",
                extras = mapOf("chat_box_id" to chatBoxId)
            )
            Result.failure(e)
        }
    }

    private fun com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatBox.toDomainChatBox(): ScoutChatBox =
        ScoutChatBox(
            id = id,
            title = title,
            lastMessagePreview = lastMessagePreview,
            lastMessageAt = lastMessageAt,
            createdAt = createdAt,
            updatedAt = updatedAt
        )

    private fun com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatMessage.toDomainChatMessage(): ScoutChatMessage =
        ScoutChatMessage(
            id = id,
            role = role,
            text = text,
            blocks = blocks.map { it.toDomain() },
            createdAt = createdAt
        )

    private fun RemoteScoutChatBlock.toDomain(): ScoutChatBlock = ScoutChatBlock(
        type = type,
        text = text,
        places = places.map { it.toDomain() },
        items = items,
        references = references.map { it.toDomain() },
        activities = activities.map { it.toDomain() },
        flights = flights.map { it.toDomain() },
        hotels = hotels.map { it.toDomain() },
        recommendation = recommendation?.let { rec ->
            ScoutChatRecommendation(
                kind = rec.kind,
                whyChosen = rec.whyChosen,
                place = rec.place?.toDomain(),
                flight = rec.flight?.toDomain(),
                hotel = rec.hotel?.toDomain()
            )
        }
    )

    override fun chatScout(request: ScoutChatRequest): Flow<ScoutChatStreamEvent> = flow {
        val remoteRequest = RemoteScoutChatRequest(
            conversationId = request.conversationId,
            messages = request.messages.map {
                RemoteScoutChatMessageRequest(role = it.role, content = it.content)
            },
            latitude = request.latitude,
            longitude = request.longitude,
            language = request.language,
            country = request.country,
            currency = request.currency
        )

        val body = api.chatScout(remoteRequest)
        // Re-emit raw SSE events as the public domain stream events. Each Block
        // is mapped through the same toDomain() pipeline the chat-history path
        // uses so the UI sees identical content shapes regardless of source.
        body.parseScoutSse(json)
            .map { event ->
                when (event) {
                    ScoutSseEvent.Thinking -> ScoutChatStreamEvent.Thinking
                    is ScoutSseEvent.Block -> ScoutChatStreamEvent.BlockReceived(event.block.toDomain())
                    is ScoutSseEvent.Completed -> ScoutChatStreamEvent.Completed(
                        conversationId = event.conversationId,
                        chatBox = event.chatBox.toDomainChatBox(),
                        relatedQuestions = event.relatedQuestions,
                    )
                    is ScoutSseEvent.Failed -> ScoutChatStreamEvent.Failed(event.code, event.userMessage)
                }
            }
            .collect { emit(it) }
    }
        .catch { t ->
            crashReporter.recordHandledException(t, "ScoutRepositoryImpl.chatScout")
            emit(ScoutChatStreamEvent.Failed(code = "INTERNAL_ERROR", userMessage = t.message ?: "Stream failed"))
        }
        .flowOn(Dispatchers.IO)

    override suspend fun searchScout(
        query: String,
        latitude: Double?,
        longitude: Double?,
        language: String?,
        conversationToken: String?
    ): Result<ScoutSearchResponse> {
        return try {
            val request = RemoteScoutSearchRequest(
                query = query,
                latitude = latitude,
                longitude = longitude,
                language = language,
                conversationToken = conversationToken
            )
            val response = api.searchScout(request)

            if (response.success && response.data != null) {
                val data = response.data
                val mappedResponse = ScoutSearchResponse(
                    places = data.places.map { dto ->
                        ScoutPlace(
                            placeId = dto.placeId,
                            name = dto.name,
                            latitude = dto.latitude,
                            longitude = dto.longitude,
                            address = dto.address,
                            rating = dto.rating,
                            userRatingsTotal = dto.userRatingsTotal,
                            isOpenNow = dto.isOpenNow,
                            photoUrls = dto.photoUrls,
                            phone = dto.phone,
                            website = dto.website,
                            types = dto.types,
                            priceLevel = dto.priceLevel,
                            aiReason = dto.aiReason,
                            isSaved = false, // This will be hydrated by SavedPlacesRepository if needed
                            tripadvisorRating = dto.tripadvisorRating,
                            tripadvisorReviewCount = dto.tripadvisorReviewCount,
                            tripadvisorRanking = dto.tripadvisorRanking,
                            tripadvisorCuisines = dto.tripadvisorCuisines,
                            tripadvisorMealTypes = dto.tripadvisorMealTypes,
                            tripadvisorDiningOptions = dto.tripadvisorDiningOptions,
                            tripadvisorImages = dto.tripadvisorImages,
                            tripadvisorReviewHighlights = dto.tripadvisorReviewHighlights.map {
                                TripadvisorReviewHighlight(
                                    category = it.category,
                                    score = it.score,
                                    summary = it.summary,
                                    quotes = it.quotes
                                )
                            },
                            tripadvisorTopReviews = dto.tripadvisorTopReviews.map {
                                TripadvisorReview(
                                    title = it.title,
                                    snippet = it.snippet,
                                    rating = it.rating,
                                    date = it.date,
                                    author = it.author
                                )
                            },
                            tripadvisorNearbyRestaurants = dto.tripadvisorNearbyRestaurants.map {
                                TripadvisorNearbyItem(
                                    title = it.title,
                                    placeId = it.placeId,
                                    rating = it.rating,
                                    reviewsCount = it.reviewsCount,
                                    distance = it.distance,
                                    thumbnail = it.thumbnail
                                )
                            },
                            tripadvisorNearbyAttractions = dto.tripadvisorNearbyAttractions.map {
                                TripadvisorNearbyItem(
                                    title = it.title,
                                    placeId = it.placeId,
                                    rating = it.rating,
                                    reviewsCount = it.reviewsCount,
                                    distance = it.distance,
                                    thumbnail = it.thumbnail
                                )
                            }
                        )
                    },
                    aiSummary = data.aiSummary,
                    aiDetails = data.aiDetails.map { detail ->
                        ScoutPlaceDetail(
                            placeIndex = detail.placeIndex,
                            title = detail.title,
                            snippet = detail.snippet
                        )
                    },
                    conversationToken = data.conversationToken,
                    relatedQuestions = data.relatedQuestions
                )
                Result.success(mappedResponse)
            } else {
                val throwable = apiFailure(response.error?.userFacing ?: "Unknown API error")
                crashReporter.recordHandledException(
                    throwable = throwable,
                    source = "ScoutRepositoryImpl.searchScout",
                    extras = mapOf("query" to query.take(80))
                )
                Result.failure(throwable)
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "ScoutRepositoryImpl.searchScout",
                extras = mapOf("query" to query.take(80))
            )
            Result.failure(e)
        }
    }
}

// ============================================================================
// Remote → domain mappers. Kept private to this file because the wire DTOs are
// also private to this layer; lifting them to public extensions would leak the
// dto package across module boundaries. The recommendation block reuses these
// mappers so it produces identical domain objects to those inside `block.places`
// etc — no separate "lite" recommendation type can drift.
// ============================================================================

private fun RemoteScoutPlace.toDomain(): ScoutPlace = ScoutPlace(
    placeId = placeId,
    name = name,
    latitude = latitude,
    longitude = longitude,
    address = address,
    rating = rating,
    userRatingsTotal = userRatingsTotal,
    isOpenNow = isOpenNow,
    photoUrls = photoUrls,
    phone = phone,
    website = website,
    types = types,
    priceLevel = priceLevel,
    aiReason = aiReason,
    isSaved = false,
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
    }
)

private fun RemoteScoutChatReference.toDomain(): ScoutChatReference =
    ScoutChatReference(title = title, url = url, source = source)

private fun RemoteScoutChatActivityStep.toDomain(): ScoutChatActivityStep =
    ScoutChatActivityStep(id = id, kind = kind, status = status)

private fun RemoteScoutChatFlight.toDomain(): ScoutChatFlight = ScoutChatFlight(
    id = id,
    airline = airline,
    airlineLogo = airlineLogo,
    flightNumber = flightNumber,
    departureAirport = departureAirport,
    arrivalAirport = arrivalAirport,
    departureTime = departureTime,
    arrivalTime = arrivalTime,
    durationMinutes = durationMinutes,
    stops = stops,
    priceFormatted = priceFormatted,
    bookingUrl = bookingUrl,
    extensions = extensions
)

private fun RemoteScoutChatHotel.toDomain(): ScoutChatHotel = ScoutChatHotel(
    id = id,
    name = name,
    placeId = placeId,
    imageUrl = imageUrl,
    rating = rating,
    reviewsCount = reviewsCount,
    pricePerNightFormatted = pricePerNightFormatted,
    totalPriceFormatted = totalPriceFormatted,
    latitude = latitude,
    longitude = longitude,
    bookingUrl = bookingUrl,
    amenities = amenities
)
