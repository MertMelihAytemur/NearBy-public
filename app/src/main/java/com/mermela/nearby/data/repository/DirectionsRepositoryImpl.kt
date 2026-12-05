package com.mermela.nearby.data.repository

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.core.crash.apiFailure
import com.mermela.nearby.core.crash.runDataOperation
import com.mermela.nearby.domain.mapper.toDomain
import com.mermela.nearby.domain.mapper.toRemote
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.RemoteDirectionsRequest
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.repository.DirectionsRepository
import com.mermela.nearby.domain.repository.RouteResult
import javax.inject.Inject

class DirectionsRepositoryImpl @Inject constructor(
    private val apiService: NearbyApiService,
    private val crashReporter: CrashReporter
) : DirectionsRepository {

    override suspend fun getRoute(
        origin: LatLng,
        destination: LatLng,
        waypoints: List<LatLng>
    ): Result<RouteResult> {
        return runDataOperation(
            crashReporter = crashReporter,
            source = "DirectionsRepositoryImpl.getRoute",
            logMessage = "Failed to fetch route",
            extras = mapOf("waypoint_count" to waypoints.size.toString())
        ) {
            val request = RemoteDirectionsRequest(
                origin = origin.toRemote(),
                destination = destination.toRemote(),
                waypoints = waypoints.map { it.toRemote() }
            )

            val response = apiService.getDirections(request)

            if (response.success && response.data != null) {
                response.data.toDomain()
            } else {
                throw apiFailure(response.error?.userFacing ?: "Directions API error")
            }
        }
    }
}
