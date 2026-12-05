package com.mermela.nearby.core.analytics

interface AnalyticsManager {
    fun logEvent(event: AnalyticsEvent)
    fun setUserProperty(name: String, value: String?)
}
