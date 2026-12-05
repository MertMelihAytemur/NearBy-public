package com.mermela.nearby.core.crash

interface CrashReporter {
    fun recordHandledException(
        throwable: Throwable,
        source: String,
        extras: Map<String, String> = emptyMap()
    )

    fun log(message: String)
}
