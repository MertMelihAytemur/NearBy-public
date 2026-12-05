package com.mermela.nearby.domain.usecase

import com.mermela.nearby.domain.repository.AiChatMessage
import com.mermela.nearby.domain.repository.PlacesRepository
import javax.inject.Inject

class ChatAiUseCase @Inject constructor(
    private val repository: PlacesRepository
) {
    suspend operator fun invoke(
        placeId: String,
        message: String,
        history: List<AiChatMessage> = emptyList()
    ): Result<String> {
        return repository.chatWithAi(placeId, message, history)
    }
}
