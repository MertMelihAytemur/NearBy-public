package com.mermela.nearby.core.analytics

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NearByAnalyticsManager @Inject constructor(
    private val firebaseAnalyticsSink: FirebaseAnalyticsSink,
    private val serverAnalyticsSink: ServerAnalyticsSink
) : AnalyticsManager {

    override fun logEvent(event: AnalyticsEvent) {
        firebaseAnalyticsSink.logEvent(event)
        serverAnalyticsSink.logEvent(event)
    }

    override fun setUserProperty(name: String, value: String?) {
        firebaseAnalyticsSink.setUserProperty(name, value)
    }
}
