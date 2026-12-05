package com.mermela.nearby.core.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.getValue

@Singleton
class FirebaseAnalyticsSink @Inject constructor(
    @ApplicationContext context: Context
) {
    private val firebaseAnalytics: FirebaseAnalytics by lazy {
        FirebaseAnalytics.getInstance(context)
    }

    fun logEvent(event: AnalyticsEvent) {
        runCatching {
            firebaseAnalytics.logEvent(
                event.name.take(MAX_EVENT_NAME_LENGTH),
                event.parameters.toFirebaseBundle()
            )
        }.onFailure { throwable ->
            Timber.w(throwable, "Failed to log Firebase Analytics event: ${event.name}")
        }
    }

    fun setUserProperty(name: String, value: String?) {
        runCatching {
            firebaseAnalytics.setUserProperty(name.take(MAX_PARAM_NAME_LENGTH), value?.take(MAX_STRING_LENGTH))
        }.onFailure { throwable ->
            Timber.w(throwable, "Failed to set Firebase Analytics user property: $name")
        }
    }

    private fun Map<String, Any?>.toFirebaseBundle(): Bundle {
        return Bundle().apply {
            this@toFirebaseBundle.forEach { (rawKey, rawValue) ->
                val key = rawKey.take(MAX_PARAM_NAME_LENGTH)
                when (rawValue) {
                    null -> Unit
                    is String -> putString(key, rawValue.take(MAX_STRING_LENGTH))
                    is Boolean -> putString(key, rawValue.toString())
                    is Int -> putLong(key, rawValue.toLong())
                    is Long -> putLong(key, rawValue)
                    is Float -> putDouble(key, rawValue.toDouble())
                    is Double -> putDouble(key, rawValue)
                    else -> putString(key, rawValue.toString().take(MAX_STRING_LENGTH))
                }
            }
        }
    }

    private companion object {
        const val MAX_EVENT_NAME_LENGTH = 40
        const val MAX_PARAM_NAME_LENGTH = 40
        const val MAX_STRING_LENGTH = 100
    }
}
