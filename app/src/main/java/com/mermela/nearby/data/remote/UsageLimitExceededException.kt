package com.mermela.nearby.data.remote

/**
 * Thrown when the server returns USAGE_LIMIT_EXCEEDED error code (HTTP 429).
 * This means the free user has exceeded their daily API usage limit.
 * The client should catch this and show a premium upsell dialog.
 */
class UsageLimitExceededException(
    val action: String = "",
    val limit: Int = 0,
    val remaining: Int = 0,
    message: String = "Daily usage limit reached. Upgrade to Premium for unlimited access."
) : Exception(message)
