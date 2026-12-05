package com.mermela.nearby.core.crash

import com.google.firebase.crashlytics.FirebaseCrashlytics
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseCrashReporter @Inject constructor() : CrashReporter {

    private val crashlytics: FirebaseCrashlytics by lazy { FirebaseCrashlytics.getInstance() }

    override fun recordHandledException(
        throwable: Throwable,
        source: String,
        extras: Map<String, String>
    ) {
        if (!throwable.shouldReportFromDataLayer()) return

        crashlytics.log(buildString {
            append("Handled data-layer exception at ")
            append(source)
            if (extras.isNotEmpty()) {
                append(" | ")
                append(
                    extras.entries.joinToString(separator = ", ") { (key, value) ->
                        "$key=${value.take(120)}"
                    }
                )
            }
        })
        crashlytics.setCustomKey("data_source", source)
        extras.forEach { (key, value) ->
            crashlytics.setCustomKey("data_$key", value.take(120))
        }
        crashlytics.recordException(throwable)
    }

    override fun log(message: String) {
        crashlytics.log(message)
    }
}
