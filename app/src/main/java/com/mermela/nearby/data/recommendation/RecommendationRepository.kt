package com.mermela.nearby.data.recommendation

import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.RecommendationDto
import com.mermela.nearby.data.remote.dto.nearby.RecommendationListResponse
import com.mermela.nearby.data.remote.dto.nearby.RecommendationPatchRequest
import javax.inject.Inject
import javax.inject.Singleton

data class RecommendationsPage(
    val items: List<RecommendationDto>,
    val unreadCount: Int,
)

interface RecommendationRepository {
    suspend fun list(unreadOnly: Boolean = false, limit: Int = 20): Result<RecommendationsPage>
    suspend fun get(id: String): Result<RecommendationDto>
    suspend fun markRead(id: String): Result<Unit>
    suspend fun markClicked(id: String): Result<Unit>
}

@Singleton
class RecommendationRepositoryImpl @Inject constructor(
    private val api: NearbyApiService,
) : RecommendationRepository {

    override suspend fun list(unreadOnly: Boolean, limit: Int): Result<RecommendationsPage> = runCatching {
        val resp: RecommendationListResponse = api.listRecommendations(unreadOnly, limit)
        RecommendationsPage(items = resp.items, unreadCount = resp.unreadCount)
    }

    override suspend fun get(id: String): Result<RecommendationDto> = runCatching {
        api.getRecommendation(id)
    }

    override suspend fun markRead(id: String): Result<Unit> = runCatching {
        api.patchRecommendation(id, RecommendationPatchRequest(status = "read"))
        Unit
    }

    override suspend fun markClicked(id: String): Result<Unit> = runCatching {
        api.patchRecommendation(id, RecommendationPatchRequest(status = "clicked"))
        Unit
    }
}
