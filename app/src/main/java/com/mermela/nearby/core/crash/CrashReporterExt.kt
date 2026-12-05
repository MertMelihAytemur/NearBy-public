package com.mermela.nearby.core.crash

import com.mermela.nearby.data.remote.PremiumRequiredException
import com.mermela.nearby.data.remote.UsageLimitExceededException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import timber.log.Timber

fun Throwable.shouldReportFromDataLayer(): Boolean = when (this) {
    is CancellationException -> false
    is PremiumRequiredException -> false
    is UsageLimitExceededException -> false
    is SecurityException -> false
    is HttpException -> code() !in listOf(401, 403)
    else -> true
}

suspend inline fun <T> runDataOperation(
    crashReporter: CrashReporter,
    source: String,
    logMessage: String,
    extras: Map<String, String> = emptyMap(),
    crossinline block: suspend () -> T
): Result<T> {
    return try {
        Result.success(block())
    } catch (throwable: Throwable) {
        if (throwable is CancellationException) throw throwable
        Timber.e(throwable, logMessage)
        crashReporter.recordHandledException(
            throwable = throwable,
            source = source,
            extras = extras
        )
        Result.failure(throwable)
    }
}

fun apiFailure(message: String): IllegalStateException = IllegalStateException(message)
