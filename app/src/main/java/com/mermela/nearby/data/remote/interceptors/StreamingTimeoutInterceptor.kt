package com.mermela.nearby.data.remote.interceptors

import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Server-Sent-Events connections are long-lived; the default 30-second read
 * timeout on the shared OkHttp client kills them. This interceptor zeroes the
 * read timeout (zero == no timeout in OkHttp) whenever the request signals it
 * wants an event-stream via `Accept: text/event-stream`. Connect and write
 * timeouts stay tight so a wedged TCP setup still surfaces quickly.
 *
 * Accept-header detection is semantically aligned with the HTTP contract — the
 * same header the server reads to decide whether to stream — and it scales for
 * free as new streaming endpoints are added without per-path special-casing.
 */
class StreamingTimeoutInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val accept = chain.request().header("Accept")
        val targetChain = if (accept != null && accept.contains(SSE_MEDIA_TYPE, ignoreCase = true)) {
            chain.withReadTimeout(0, TimeUnit.MILLISECONDS)
        } else {
            chain
        }
        return targetChain.proceed(chain.request())
    }

    private companion object {
        const val SSE_MEDIA_TYPE = "text/event-stream"
    }
}
