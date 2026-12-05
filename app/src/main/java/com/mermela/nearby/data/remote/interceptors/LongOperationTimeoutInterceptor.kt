package com.mermela.nearby.data.remote.interceptors

import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class LongOperationTimeoutInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(HEADER) == null) return chain.proceed(request)
        val stripped = request.newBuilder().removeHeader(HEADER).build()
        return chain.withReadTimeout(LONG_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS).proceed(stripped)
    }

    private companion object {
        const val HEADER = "X-Long-Operation"
        const val LONG_READ_TIMEOUT_SECONDS = 130
    }
}
