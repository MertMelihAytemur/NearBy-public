package com.mermela.nearby.data.remote.interceptors

import com.mermela.nearby.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val url = originalRequest.url.toString()
        if (url.contains("googleapis.com") || url.contains("auth/google") || url.contains("auth/guest") || url.contains("auth/refresh")) {
            return chain.proceed(originalRequest)
        }

        val token = tokenManager.currentAccessToken()
        val userId = tokenManager.currentUserId()

        val requestBuilder = originalRequest.newBuilder()
        if (!token.isNullOrEmpty()) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }
        if (!userId.isNullOrEmpty()) {
            requestBuilder.addHeader("X-User-Id", userId)
        }

        return chain.proceed(requestBuilder.build())
    }
}
