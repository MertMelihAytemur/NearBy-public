package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Search type enum - matches backend SearchType.
 */
@Serializable
enum class RemoteSearchType {
    @SerialName("text") TEXT,
    @SerialName("nearby") NEARBY,
    @SerialName("autocomplete") AUTOCOMPLETE
}

/**
 * Request to add a recent search.
 */
@Serializable
data class RemoteAddRecentSearchRequest(
    @SerialName("query") val query: String,
    @SerialName("searchType") val searchType: RemoteSearchType = RemoteSearchType.TEXT,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null
)

/**
 * Response for recent search.
 */
@Serializable
data class RemoteRecentSearchResponse(
    @SerialName("id") val id: String,
    @SerialName("query") val query: String,
    @SerialName("searchType") val remoteSearchType: RemoteSearchType,
    @SerialName("latitude") val latitude: Double?,
    @SerialName("longitude") val longitude: Double?,
    @SerialName("searchedAt") val searchedAt: Long
)

/**
 * List of recent searches response.
 */
@Serializable
data class RemoteRecentSearchesListResponse(
    @SerialName("searches") val searches: List<RemoteRecentSearchResponse>
)
