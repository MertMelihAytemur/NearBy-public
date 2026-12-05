package com.mermela.nearby.data.discoveries

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Retrofit interface for the v2 assistant discoveries (Keşifler) API. */
interface AssistantDiscoveryApi {

    @GET("/v2/assistant/discoveries")
    suspend fun list(): DiscoveryListResponseDto

    @POST("/v2/assistant/discoveries")
    suspend fun create(@Body body: CreateDiscoveryRequestDto): AssistantDiscoveryDto

    @GET("/v2/assistant/discoveries/{id}")
    suspend fun get(@Path("id") id: String): AssistantDiscoveryDto

    @DELETE("/v2/assistant/discoveries/{id}")
    suspend fun delete(@Path("id") id: String)
}
