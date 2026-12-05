package com.mermela.nearby.data.remote.interceptors

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.remote.AppDialogManager
import com.mermela.nearby.data.remote.dto.nearby.AppDialogDto
import com.mermela.nearby.data.subscription.PaywallTrigger
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OkHttp interceptor that checks every API response for a "dialog" key.
 * If found, parses it and forwards to AppDialogManager.
 * Re-builds the response body so downstream consumers can still read it.
 */
@Singleton
class AppDialogInterceptor @Inject constructor(
    private val appDialogManager: AppDialogManager,
    private val crashReporter: CrashReporter,
    private val paywallTrigger: PaywallTrigger
) : Interceptor {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalResponse = chain.proceed(chain.request())
        val responseBody = originalResponse.body ?: return originalResponse
        val contentType = responseBody.contentType()
        // Don't read SSE streams — .string() drains to EOF and would buffer
        // the entire assistant stream, killing incremental event delivery.
        if (contentType?.subtype.equals("event-stream", ignoreCase = true)) {
            return originalResponse
        }
        val content = responseBody.string()

        if (content.isNotEmpty()) {
            try {
                val jsonObject = JSONObject(content)
                if (jsonObject.has("dialog") && !jsonObject.isNull("dialog")) {
                    val dialogJson = jsonObject.getJSONObject("dialog").toString()
                    val dialog = json.decodeFromString<AppDialogDto>(dialogJson)
                    appDialogManager.handle(dialog)
                }

                // Premium gating: server returns 403 PREMIUM_REQUIRED or 429
                // USAGE_LIMIT_EXCEEDED → open the paywall from wherever the user is.
                val status = originalResponse.code
                if (status == 403 || status == 429) {
                    when (jsonObject.optJSONObject("error")?.optString("code")) {
                        "PREMIUM_REQUIRED" -> paywallTrigger.trigger(PaywallTrigger.Reason.PREMIUM_REQUIRED)
                        "USAGE_LIMIT_EXCEEDED" -> paywallTrigger.trigger(PaywallTrigger.Reason.USAGE_LIMIT_EXCEEDED)
                    }
                }
            } catch (e: Exception) {
                Timber.w(e, "AppDialogInterceptor: failed to parse dialog from response")
                crashReporter.recordHandledException(
                    throwable = e,
                    source = "AppDialogInterceptor.intercept"
                )
            }
        }

        val newBody = content.toResponseBody(contentType)
        return originalResponse.newBuilder().body(newBody).build()
    }
}
