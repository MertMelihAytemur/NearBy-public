package com.mermela.nearby.domain.model

import com.mermela.nearby.BuildConfig

object SubscriptionConstants {
    val REVENUECAT_API_KEY: String = BuildConfig.REVENUECAT_API_KEY

    /**
     * Master kill-switch. When true, real RevenueCat entitlements are honored
     * (free users are gated; premium unlocks everything). Flip back to false to
     * instantly treat every user as Pro (emergency disable). Single source of
     * truth: don't hardcode pro state anywhere else. Server is the real gate —
     * this only controls client-side UX.
     */
    const val SUBSCRIPTIONS_ENABLED = true

    // Entitlement ID configured in RevenueCat dashboard
    const val ENTITLEMENT_PRO = "NearBy Pro"
    
    // Product identifiers (must match RevenueCat dashboard)
    const val PRODUCT_WEEKLY = "weekly"
    const val PRODUCT_YEARLY = "yearly"
    
    // Free tier limits
    const val FREE_SAVED_PLACES_LIMIT = 10
    
    // Free tier daily API limits (must match server-side UsageLimitService)
    const val FREE_DAILY_SEARCH_LIMIT = 15
    const val FREE_DAILY_DETAIL_LIMIT = 20
    const val FREE_DAILY_AUTOCOMPLETE_LIMIT = 30
    const val FREE_DAILY_SWIPE_DECK_LIMIT = 5
}

enum class SubscriptionPlan(
    val productId: String,
    val displayName: String,
    val period: String
) {
    WEEKLY(
        productId = SubscriptionConstants.PRODUCT_WEEKLY,
        displayName = "Haftalık",
        period = "/hafta"
    ),
    YEARLY(
        productId = SubscriptionConstants.PRODUCT_YEARLY,
        displayName = "Yıllık",
        period = "/yıl"
    )
}

data class SubscriptionStatus(
    // Real paid-subscription state for display (badge vs upgrade CTA). NOT the
    // gating switch — feature access goes through SubscriptionManager.isProUser().
    val isProUser: Boolean = false,
    val activeSubscription: SubscriptionPlan? = null,
    val expirationDate: String? = null,
    val isLoading: Boolean = true
)
