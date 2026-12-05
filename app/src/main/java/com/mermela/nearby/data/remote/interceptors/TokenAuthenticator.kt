package com.mermela.nearby.data.remote.interceptors

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.local.TokenManager
import com.mermela.nearby.domain.repository.AuthRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class TokenAuthenticator @Inject constructor(
    private val authRepositoryProvider: Provider<AuthRepository>,
    private val tokenManager: TokenManager,
    private val crashReporter: CrashReporter
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= MAX_REFRESH_ATTEMPTS) {
            return null
        }

        synchronized(this) {
            val currentToken = tokenManager.currentAccessToken()
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")

            if (!currentToken.isNullOrEmpty() && currentToken != requestToken) {
                Timber.d("TokenAuthenticator: token already refreshed by another request")
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val refreshed = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    kotlinx.coroutines.withTimeoutOrNull(5000) {
                        authRepositoryProvider.get().performTokenRefresh()
                    } ?: false
                } catch (e: Exception) {
                    crashReporter.recordHandledException(
                        throwable = e,
                        source = "TokenAuthenticator.authenticate"
                    )
                    false
                }
            }

            if (refreshed) {
                val newToken = tokenManager.currentAccessToken()
                if (!newToken.isNullOrEmpty()) {
                    Timber.d("TokenAuthenticator: refresh successful, retrying request")
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer $newToken")
                        .build()
                }
            }

            crashReporter.log("auth: token refresh failed, request not retried")
            return null
        }
    }

    private fun responseCount(response: Response): Int {
        var result = 1
        var prior = response.priorResponse
        while (prior != null) {
            result++
            prior = prior.priorResponse
        }
        return result
    }

    companion object {
        private const val MAX_REFRESH_ATTEMPTS = 2
    }
}
