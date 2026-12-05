package com.mermela.nearby.data.remote.api

import com.mermela.nearby.data.AssistantChatRequest
import com.mermela.nearby.data.AssistantChipsResponse
import com.mermela.nearby.data.remote.dto.nearby.*
import com.mermela.nearby.data.trips.TripIntentCancelRequest
import com.mermela.nearby.data.trips.TripIntentCancelResponse
import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import retrofit2.http.Body
import retrofit2.http.POST

interface NearbyApiService {

    // --- Analytics ---

    @POST("analytics/events")
    suspend fun trackAnalyticsEvent(
        @Body request: AnalyticsEventRequest
    ): NearbyApiResponse<AnalyticsEventResponse>

    // --- Places ---

    @POST("places/search")
    suspend fun searchPlaces(
        @Body request: RemotePlaceSearchRequest
    ): NearbyApiResponse<RemotePlacesListResponse>

    @POST("places/nearby")
    suspend fun searchNearby(
        @Body request: RemoteNearbySearchRequest
    ): NearbyApiResponse<RemotePlacesListResponse>

    @POST("places/nearby/batch")
    suspend fun searchNearbyBatch(
        @Body request: RemoteBatchNearbySearchRequest
    ): NearbyApiResponse<RemoteBatchNearbySearchResponse>

    @POST("places/autocomplete")
    suspend fun getAutocomplete(
        @Body request: RemoteAutocompleteRequest
    ): NearbyApiResponse<RemoteAutocompleteResponse>

    @retrofit2.http.GET("places/{placeId}")
    suspend fun getPlaceDetails(
        @retrofit2.http.Path("placeId") placeId: String
    ): NearbyApiResponse<NearbyPlaceDto>

    @POST("places/photo")
    suspend fun getPhotoUri(
        @Body request: PhotoRequest
    ): NearbyApiResponse<PhotoResponse>

    // --- Directions ---

    @POST("directions")
    suspend fun getDirections(
        @Body request: RemoteDirectionsRequest
    ): NearbyApiResponse<RemoteRouteResult>

    // --- Saved Places ---

    @retrofit2.http.GET("saved-places")
    suspend fun getSavedPlaces(
        @retrofit2.http.Query("limit") limit: Int = 100,
        @retrofit2.http.Query("offset") offset: Int = 0
    ): NearbyApiResponse<RemoteSavedPlacesListResponse>

    @POST("saved-places")
    suspend fun savePlace(
        @Body request: RemoteSavePlaceRequest
    ): NearbyApiResponse<RemoteSavedPlaceResponse>

    @POST("saved-places/toggle")
    suspend fun toggleSavePlace(
        @Body request: RemoteSavePlaceRequest
    ): NearbyApiResponse<RemotePlaceSavedStatus>

    @retrofit2.http.DELETE("saved-places/by-place/{placeId}")
    suspend fun deleteSavedPlaceByPlaceId(
        @retrofit2.http.Path("placeId") placeId: String
    ): retrofit2.Response<Unit>

    // --- Recent Searches ---

    @retrofit2.http.GET("searches/recent")
    suspend fun getRecentSearches(
        @retrofit2.http.Query("limit") limit: Int = 20
    ): NearbyApiResponse<RemoteRecentSearchesListResponse>

    @POST("searches/recent")
    suspend fun addRecentSearch(
        @Body request: RemoteAddRecentSearchRequest
    ): NearbyApiResponse<RemoteRecentSearchResponse>

    @retrofit2.http.DELETE("searches/recent")
    suspend fun clearRecentSearches(): retrofit2.Response<Unit>

    // --- AI Chat ---

    @POST("ai/chat")
    suspend fun chatAi(
        @Body request: RemoteAiChatRequest
    ): NearbyApiResponse<RemoteAiChatResponse>

    // --- User / Premium ---

    @POST("user/premium/verify")
    suspend fun verifyPremiumStatus(
        @Body request: PremiumVerifyRequest
    ): NearbyApiResponse<UserResponse>

    @retrofit2.http.GET("user/entitlements")
    suspend fun getEntitlements(): NearbyApiResponse<EntitlementsDto>

    @POST("user/feedback")
    suspend fun submitFeedback(
        @Body request: SubmitFeedbackRequest
    ): NearbyApiResponse<SubmitFeedbackResponse>

    // --- Account ---

    @retrofit2.http.DELETE("user/account")
    suspend fun deleteAccount(): NearbyApiResponse<DeleteAccountResponse>

    // --- Notifications (FCM) ---

    @POST("notifications/register")
    suspend fun registerFcmToken(
        @Body request: RegisterFcmTokenRequest
    ): RegisterFcmTokenResponse

    @retrofit2.http.DELETE("notifications/unregister")
    suspend fun unregisterFcmToken(
        @Body request: RegisterFcmTokenRequest
    ): RegisterFcmTokenResponse

    // --- Recommendations (v2, conversation-history driven push feed) ---

    @retrofit2.http.GET("/v2/recommendations")
    suspend fun listRecommendations(
        @retrofit2.http.Query("unreadOnly") unreadOnly: Boolean? = null,
        @retrofit2.http.Query("limit") limit: Int? = null,
    ): RecommendationListResponse

    @retrofit2.http.GET("/v2/recommendations/{id}")
    suspend fun getRecommendation(
        @retrofit2.http.Path("id") id: String
    ): RecommendationDto

    @retrofit2.http.PATCH("/v2/recommendations/{id}")
    suspend fun patchRecommendation(
        @retrofit2.http.Path("id") id: String,
        @Body request: RecommendationPatchRequest,
    ): Map<String, Boolean>

    // --- Roam Mode (v2, background passive discovery) ---

    @retrofit2.http.POST("/v2/roam/start")
    suspend fun roamStart(
        @Body request: RoamStartRequest,
    ): RoamSessionDto

    @retrofit2.http.POST("/v2/roam/{id}/ping")
    suspend fun roamPing(
        @retrofit2.http.Path("id") sessionId: String,
        @Body request: RoamPingBatchRequest,
    ): RoamPingBatchResponse

    @retrofit2.http.POST("/v2/roam/{id}/stop")
    suspend fun roamStop(
        @retrofit2.http.Path("id") sessionId: String,
    ): Map<String, Boolean>

    @retrofit2.http.GET("/v2/roam/{id}/timeline")
    suspend fun roamTimeline(
        @retrofit2.http.Path("id") sessionId: String,
    ): RoamTimelineResponse

    @retrofit2.http.GET("/v2/roam/sessions")
    suspend fun roamSessions(
        @retrofit2.http.Query("limit") limit: Int? = null,
    ): RoamSessionListResponse

    @retrofit2.http.GET("/v2/roam/active")
    suspend fun roamActive(): retrofit2.Response<RoamSessionDto>

    @retrofit2.http.DELETE("/v2/roam/sessions/{id}")
    suspend fun roamDeleteSession(
        @retrofit2.http.Path("id") sessionId: String,
    ): Map<String, Boolean>

    @retrofit2.http.GET("/v2/roam/consent")
    suspend fun roamConsentGet(): retrofit2.Response<com.mermela.nearby.data.remote.dto.nearby.RoamConsentDto>

    @retrofit2.http.POST("/v2/roam/consent")
    suspend fun roamConsentGrant(
        @Body request: com.mermela.nearby.data.remote.dto.nearby.RoamConsentRequest,
    ): retrofit2.Response<com.mermela.nearby.data.remote.dto.nearby.RoamConsentDto>

    @retrofit2.http.DELETE("/v2/roam/consent")
    suspend fun roamConsentWithdraw()

    @retrofit2.http.DELETE("/v2/roam/data")
    suspend fun roamWipeHistory()

    @retrofit2.http.GET("/v2/roam/history/discoveries")
    suspend fun roamHistoryDiscoveries(
        @retrofit2.http.Query("limit") limit: Int? = null,
    ): com.mermela.nearby.data.remote.dto.nearby.RoamHistoryDiscoveriesResponse

    // --- Visual Search ---

    @retrofit2.http.Multipart
    @POST("visual-search/image")
    suspend fun visualSearchImage(
        @retrofit2.http.Part file: okhttp3.MultipartBody.Part
    ): VisualSearchResponse

    @POST("visual-search/link")
    suspend fun visualSearchLink(
        @Body request: VisualSearchLinkRequest
    ): VisualSearchResponse

    @retrofit2.http.GET("visual-search/status/{jobId}")
    suspend fun visualSearchStatus(
        @retrofit2.http.Path("jobId") jobId: String
    ): VisualSearchResponse

    @retrofit2.http.GET("visual-search/history")
    suspend fun visualSearchHistory(
        @retrofit2.http.Query("limit") limit: Int = 12
    ): VisualSearchHistoryResponse

    // --- Scout (AI Search) ---

    @retrofit2.http.GET("scout/boxes")
    suspend fun getScoutChatBoxes(): NearbyApiResponse<RemoteScoutChatBoxListResponse>

    @POST("scout/boxes")
    suspend fun createScoutChatBox(
        @Body request: RemoteCreateScoutChatBoxRequest
    ): NearbyApiResponse<RemoteScoutChatBox>

    @retrofit2.http.GET("scout/boxes/{chatBoxId}")
    suspend fun getScoutChatHistory(
        @retrofit2.http.Path("chatBoxId") chatBoxId: String
    ): NearbyApiResponse<RemoteScoutChatHistoryResponse>

    @retrofit2.http.PUT("scout/boxes/{chatBoxId}")
    suspend fun updateScoutChatBox(
        @retrofit2.http.Path("chatBoxId") chatBoxId: String,
        @Body request: RemoteUpdateScoutChatBoxRequest
    ): NearbyApiResponse<RemoteScoutChatBox>

    @retrofit2.http.DELETE("scout/boxes/{chatBoxId}")
    suspend fun deleteScoutChatBox(
        @retrofit2.http.Path("chatBoxId") chatBoxId: String
    ): NearbyApiResponse<RemoteDeleteScoutChatBoxResponse>

    /**
     * Sends a chat turn and streams the assistant's answer back as Server-Sent
     * Events. The repository walks the response line-by-line via ScoutSseParser
     * to emit a Flow of ScoutChatStreamEvent.
     *
     * The Accept header lists `text/event-stream` first (which is what the
     * route handler produces on success) and `application/json` second so
     * pre-route error responses (auth, rate-limit, validation handled by
     * StatusPages) can still be rendered as JSON. Without the JSON fallback
     * the server returns 406 for any failure before the SSE writer opens.
     * StreamingTimeoutInterceptor detects the leading event-stream token and
     * zeroes the OkHttp read timeout for this call.
     */
    @retrofit2.http.Streaming
    @retrofit2.http.Headers("Accept: text/event-stream, application/json")
    @POST("scout/chat")
    suspend fun chatScout(
        @Body request: com.mermela.nearby.data.remote.dto.nearby.RemoteScoutChatRequest
    ): okhttp3.ResponseBody

    // Absolute path: Retrofit base URL ends in /v1/, assistant v2 lives under /v2/.
    @retrofit2.http.Streaming
    @retrofit2.http.Headers("Accept: text/event-stream, application/json")
    @POST("/v2/assistant/chat")
    suspend fun chatAssistant(
        @Body request: AssistantChatRequest
    ): okhttp3.ResponseBody

    @retrofit2.http.DELETE("/v2/assistant/history")
    suspend fun assistantWipeHistory()

    @retrofit2.http.Streaming
    @retrofit2.http.Headers("Accept: text/event-stream, application/json")
    @POST("/v2/assistant/trip-intent/submit")
    suspend fun submitTripIntent(
        @Body request: TripIntentSubmitRequest
    ): okhttp3.ResponseBody

    @POST("/v2/assistant/trip-intent/cancel")
    suspend fun cancelTripIntent(
        @Body request: TripIntentCancelRequest
    ): TripIntentCancelResponse

    @retrofit2.http.Streaming
    @retrofit2.http.Headers("Accept: text/event-stream")
    @retrofit2.http.GET("/v2/places/{placeId}/detail")
    suspend fun placeDetail(
        @retrofit2.http.Path("placeId") placeId: String,
        @retrofit2.http.Query("lang") lang: String = "tr",
        @retrofit2.http.Query("refresh") refresh: Boolean = false,
    ): okhttp3.ResponseBody

    @POST("/v2/dialog/seen")
    suspend fun dialogSeen(
        @Body request: com.mermela.nearby.core.dialog.DialogSeenRequest,
    )

    @retrofit2.http.GET("/v2/assistant/chips")
    suspend fun getAssistantChips(): AssistantChipsResponse

    @POST("scout/search")
    suspend fun searchScout(
        @Body request: RemoteScoutSearchRequest
    ): NearbyApiResponse<RemoteScoutSearchResponse>

    // --- Native Maps Data ---

    @retrofit2.http.GET("places/maps/search")
    suspend fun mapsSearch(
        @retrofit2.http.Query("q") query: String,
        @retrofit2.http.Query("lat") lat: Double,
        @retrofit2.http.Query("lng") lng: Double,
        @retrofit2.http.Query("zoom") zoom: Int = 14
    ): NearbyApiResponse<RemoteMapsSearchResponse>

    @retrofit2.http.GET("places/maps/detail")
    suspend fun mapsDetail(
        @retrofit2.http.Query("place_id") placeId: String? = null,
        @retrofit2.http.Query("data_cid") dataCid: String? = null
    ): NearbyApiResponse<RemoteMapsPlaceResult>

    @retrofit2.http.GET("places/maps/reviews")
    suspend fun mapsReviews(
        @retrofit2.http.Query("place_id") placeId: String? = null,
        @retrofit2.http.Query("data_id") dataId: String? = null,
        @retrofit2.http.Query("sort_by") sortBy: String = "qualityScore",
        @retrofit2.http.Query("next_page_token") nextPageToken: String? = null,
        @retrofit2.http.Query("num") num: Int? = null
    ): NearbyApiResponse<RemoteMapsReviewsResponse>

    @retrofit2.http.GET("places/maps/photos")
    suspend fun mapsPhotos(
        @retrofit2.http.Query("data_id") dataId: String,
        @retrofit2.http.Query("category_id") categoryId: String? = null,
        @retrofit2.http.Query("next_page_token") nextPageToken: String? = null
    ): NearbyApiResponse<RemoteMapsPhotosResponse>

    @retrofit2.http.GET("places/maps/autocomplete")
    suspend fun mapsAutocomplete(
        @retrofit2.http.Query("q") query: String,
        @retrofit2.http.Query("lat") lat: Double? = null,
        @retrofit2.http.Query("lng") lng: Double? = null
    ): NearbyApiResponse<RemoteMapsAutocompleteResponse>

    @retrofit2.http.GET("places/maps/directions")
    suspend fun mapsDirections(
        @retrofit2.http.Query("start") start: String,
        @retrofit2.http.Query("end") end: String,
        @retrofit2.http.Query("travel_mode") travelMode: Int = 0
    ): NearbyApiResponse<RemoteMapsDirectionsResponse>

    // --- Events ---

    @retrofit2.http.GET("places/events")
    suspend fun getEvents(
        @retrofit2.http.Query("city") city: String,
        @retrofit2.http.Query("start") start: Int? = null
    ): NearbyApiResponse<RemoteGoogleEventsResponse>

    // --- Landing (Splash check) ---

    @retrofit2.http.GET("landing")
    suspend fun getLanding(): NearbyApiResponse<LandingResponse>
}
