package com.mermela.nearby.data.remote.interceptors

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.core.dialog.AppDialogConfigHandler
import com.mermela.nearby.core.dialog.RemoteDialog
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfigKeyCheckerInterceptor @Inject constructor(
    private val handler: AppDialogConfigHandler,
    private val crashReporter: CrashReporter,
) : Interceptor {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalResponse = chain.proceed(chain.request())
        val responseBody = originalResponse.body ?: return originalResponse
        val contentType = responseBody.contentType()
        // Never consume an SSE stream — .string() reads to EOF, which would
        // buffer the whole assistant stream and break incremental delivery.
        // (Streaming responses carry their dialog via a `dialog_config` event.)
        if (contentType?.subtype.equals("event-stream", ignoreCase = true)) {
            return originalResponse
        }
        val content = responseBody.string()

        if (content.isNotEmpty()) {
            try {
                val root = JSONObject(content)
                val config = if (root.has("config") && !root.isNull("config")) {
                    root.getJSONObject("config")
                } else null
                if (config != null && config.has("dialog") && !config.isNull("dialog")) {
                    val dialogJson = config.getJSONObject("dialog").toString()
                    val dialog = json.decodeFromString<RemoteDialog>(dialogJson)
                    handler.enqueue(dialog)
                }
            } catch (e: Exception) {
                Timber.w(e, "ConfigKeyChecker: failed to parse config.dialog")
                crashReporter.recordHandledException(
                    throwable = e,
                    source = "ConfigKeyCheckerInterceptor.intercept",
                )
            }
        }

        val newBody = content.toResponseBody(contentType)
        return originalResponse.newBuilder().body(newBody).build()
    }
}
