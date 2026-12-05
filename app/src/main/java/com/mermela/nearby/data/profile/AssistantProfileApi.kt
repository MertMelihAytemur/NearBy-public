package com.mermela.nearby.data.profile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH

/**
 * Retrofit interface for the assistant v2 profile endpoints
 * (nearbyserver ProfileStatsRoutes). `getStats` feeds the profile-card
 * stat rows; `updateProfile` persists onboarding's captured taste into
 * the durable UserProfile the assistant + trip form already read.
 */
interface AssistantProfileApi {

    @GET("/v2/assistant/profile/stats")
    suspend fun getStats(): ProfileStatsDto

    @PATCH("/v2/assistant/profile")
    suspend fun updateProfile(@Body body: ProfilePatchDto)
}

@Serializable
data class ProfilePatchDto(
    @SerialName("savedThemes") val savedThemes: List<String>? = null,
    @SerialName("diet") val diet: String? = null,
    @SerialName("cuisineLikes") val cuisineLikes: List<String>? = null,
    @SerialName("budgetTier") val budgetTier: String? = null,
    @SerialName("partyDefault") val partyDefault: String? = null,
    @SerialName("language") val language: String? = null,
)

@Serializable
data class ProfileStatsDto(
    @SerialName("conversations") val conversations: Int,
    @SerialName("savedPlaces") val savedPlaces: Int,
    @SerialName("tripsCount") val tripsCount: Int = 0,
    @SerialName("memberMonths") val memberMonths: Int = 0,
    @SerialName("discoveries") val discoveries: Int = 0,
)
