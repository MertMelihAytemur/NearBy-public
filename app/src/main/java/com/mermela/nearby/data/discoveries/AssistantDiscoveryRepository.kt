package com.mermela.nearby.data.discoveries

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Domain wrapper over [AssistantDiscoveryApi]. Mirrors AssistantTripRepository
 * so the Travel tab can load trips + discoveries with the same shape.
 */
interface AssistantDiscoveryRepository {
    suspend fun list(): Result<List<DiscoveryListItemDto>>
    suspend fun get(id: String): Result<AssistantDiscoveryDto>
    suspend fun create(request: CreateDiscoveryRequestDto): Result<AssistantDiscoveryDto>
    suspend fun delete(id: String): Result<Unit>
}

@Singleton
class AssistantDiscoveryRepositoryImpl @Inject constructor(
    private val api: AssistantDiscoveryApi,
) : AssistantDiscoveryRepository {

    override suspend fun list(): Result<List<DiscoveryListItemDto>> = runCatching {
        api.list().discoveries
    }

    override suspend fun get(id: String): Result<AssistantDiscoveryDto> = runCatching {
        api.get(id)
    }

    override suspend fun create(request: CreateDiscoveryRequestDto): Result<AssistantDiscoveryDto> = runCatching {
        api.create(request)
    }

    override suspend fun delete(id: String): Result<Unit> = runCatching {
        api.delete(id)
    }
}
