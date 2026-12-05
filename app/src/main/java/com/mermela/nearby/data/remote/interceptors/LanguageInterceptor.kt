package com.mermela.nearby.data.remote.interceptors

import android.content.Context
import com.mermela.nearby.BuildConfig
import com.mermela.nearby.core.language.LanguagePreferences
import com.mermela.nearby.core.language.normalizedAppLanguageCode
import com.mermela.nearby.core.language.speechLocaleTagForLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Adds locale + app-version headers, plus the `Api-Version` handshake that the
 * server enforces in soft mode (missing → accept and log; unsupported → 400
 * "upgrade the app"). Bumping this value is what tells the server we are
 * speaking a new contract version.
 */
class LanguageInterceptor @Inject constructor(
    @ApplicationContext private val appContext: Context
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val appLanguage = normalizedAppLanguageCode(LanguagePreferences.getAppLanguage(appContext))
        val localeTag = speechLocaleTagForLanguage(appLanguage)

        val request = chain.request().newBuilder()
            .header("Accept-Language", appLanguage)
            .header("X-App-Language", appLanguage)
            .header("X-App-Locale", localeTag)
            .header("X-App-Version-Code", BuildConfig.VERSION_CODE.toString())
            .header(API_VERSION_HEADER, API_VERSION_VALUE)
            .build()

        return chain.proceed(request)
    }

    private companion object {
        const val API_VERSION_HEADER = "Api-Version"
        const val API_VERSION_VALUE = "v1"
    }
}
