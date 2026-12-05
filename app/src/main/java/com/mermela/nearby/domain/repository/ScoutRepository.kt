package com.mermela.nearby.domain.repository

import com.mermela.nearby.domain.model.ScoutChatBox
import com.mermela.nearby.domain.model.ScoutChatHistoryResponse
import com.mermela.nearby.domain.model.ScoutChatRequest
import com.mermela.nearby.domain.model.ScoutChatStreamEvent
import com.mermela.nearby.domain.model.ScoutSearchResponse
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for Scout (AI-powered place discovery).
 */
interface ScoutRepository {

    suspend fun getChatBoxes(): Result<List<ScoutChatBox>>

    suspend fun createChatBox(title: String? = null): Result<ScoutChatBox>

    suspend fun getChatHistory(chatBoxId: String): Result<ScoutChatHistoryResponse>

    suspend fun updateChatBox(chatBoxId: String, title: String): Result<ScoutChatBox>

    suspend fun deleteChatBox(chatBoxId: String): Result<Boolean>

    /**
     * Sends a chat turn and streams the assistant's answer back. Emits a
     * [ScoutChatStreamEvent.Thinking] the moment the server acknowledges the
     * turn, one [ScoutChatStreamEvent.BlockReceived] per structured block as
     * it arrives, and either [ScoutChatStreamEvent.Completed] or
     * [ScoutChatStreamEvent.Failed] before terminating. The flow handles its
     * own IO scheduling — collect from any dispatcher.
     */
    fun chatScout(request: ScoutChatRequest): Flow<ScoutChatStreamEvent>

    /**
     * Search for places using natural language inquiry.
     */
    suspend fun searchScout(
        query: String,
        latitude: Double? = null,
        longitude: Double? = null,
        language: String? = null,
        conversationToken: String? = null
    ): Result<ScoutSearchResponse>
}
