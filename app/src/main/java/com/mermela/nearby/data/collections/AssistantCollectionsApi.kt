package com.mermela.nearby.data.collections

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit interface for the assistant v2 place-collections API.
 * Lives under `/v2/assistant/{collections, places}` on nearbyserver
 * (V27 migration + PlaceCollectionsRoutes). Auth handled by the same
 * authenticated OkHttpClient the rest of the v2 stack uses
 * (`@NearbyRetrofit`).
 *
 * Write endpoints (`places/viewed` + `places/saved`) return 204
 * No Content on success; the Retrofit `Unit` return type collapses
 * the response.
 */
interface AssistantCollectionsApi {

    @GET("/v2/assistant/collections")
    suspend fun getSummaries(): CollectionsResponseDto

    @GET("/v2/assistant/collections/{type}")
    suspend fun listCollection(
        @Path("type") type: String,
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null,
    ): CollectionListResponseDto

    @POST("/v2/assistant/places/viewed")
    suspend fun postViewed(@Body request: PlaceUpsertRequestDto)

    @POST("/v2/assistant/places/saved")
    suspend fun postSaved(@Body request: SaveToggleRequestDto)

    @DELETE("/v2/assistant/collections/{type}/{placeId}")
    suspend fun deleteFromCollection(
        @Path("type") type: String,
        @Path("placeId") placeId: String,
    )
}
