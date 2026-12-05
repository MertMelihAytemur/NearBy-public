package com.mermela.nearby.domain

sealed interface ChatMessage {
    val id: String

    data class User(
        override val id: String,
        val text: String,
        val timestamp: Long,
    ) : ChatMessage

    data class AssistantText(
        override val id: String,
        val text: String,
        val streaming: Boolean,
        val timestamp: Long = System.currentTimeMillis(),
    ) : ChatMessage

    data class Card(
        override val id: String,
        val cardType: String,
        val rawJson: String,
        val consumed: Boolean = false,
        /**
         * Interactive form cards (flight_form/trip_form/clarify) arrive mid-turn
         * as a tool side-event; this holds them hidden until the turn finishes so
         * they don't pop in over a still-running activity trace.
         */
        val deferred: Boolean = false,
    ) : ChatMessage

    data class MarkerGroup(
        override val id: String,
        val markers: List<MarkerState>,
        val layer: String,
        /**
         * True while a "Daha fazla öner" pagination request is in
         * flight for this group. The carousel renders 3 shimmer
         * placeholders at the tail until the server's MapUpdate
         * (mode="add") arrives and the reducer flips this back to
         * false.
         */
        val loadingMore: Boolean = false,
        val streaming: Boolean = false,
        val targetTotal: Int? = null,
    ) : ChatMessage
}
