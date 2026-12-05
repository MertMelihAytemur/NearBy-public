package com.mermela.nearby.data.remote

/**
 * Thrown when the server returns PREMIUM_REQUIRED error code (HTTP 403).
 * This means the user tried to access a premium feature without an active subscription.
 * The client should catch this and navigate to the paywall.
 */
class PremiumRequiredException(
    message: String = "Premium subscription required"
) : Exception(message)
