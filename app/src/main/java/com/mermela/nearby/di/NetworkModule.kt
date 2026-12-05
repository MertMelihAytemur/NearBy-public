package com.mermela.nearby.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.mermela.nearby.BuildConfig
import com.mermela.nearby.data.collections.AssistantCollectionsApi
import com.mermela.nearby.data.discoveries.AssistantDiscoveryApi
import com.mermela.nearby.data.profile.AssistantProfileApi
import com.mermela.nearby.data.remote.api.AuthApiService
import com.mermela.nearby.data.remote.api.DirectionsApiService
import com.mermela.nearby.data.remote.api.LocationApiService
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.trips.AssistantTripApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json {
        return Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            coerceInputValues = true
        }
    }

    @Provides
    @Singleton
    @BaseClient
    fun provideBaseOkHttpClient(
        languageInterceptor: com.mermela.nearby.data.remote.interceptors.LanguageInterceptor,
        streamingTimeoutInterceptor: com.mermela.nearby.data.remote.interceptors.StreamingTimeoutInterceptor,
        longOperationTimeoutInterceptor: com.mermela.nearby.data.remote.interceptors.LongOperationTimeoutInterceptor,
    ): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.HEADERS
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
            redactHeader("X-User-Id")
        }

        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(languageInterceptor)
            // Path-based: zeroes the read timeout for SSE endpoints. Must be
            // added before any interceptor that proceeds the chain.
            .addInterceptor(streamingTimeoutInterceptor)
            .addInterceptor(longOperationTimeoutInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @AuthenticatedClient
    fun provideAuthenticatedOkHttpClient(
        @BaseClient baseClient: OkHttpClient,
        authInterceptor: com.mermela.nearby.data.remote.interceptors.AuthInterceptor,
        tokenAuthenticator: com.mermela.nearby.data.remote.interceptors.TokenAuthenticator,
        appDialogInterceptor: com.mermela.nearby.data.remote.interceptors.AppDialogInterceptor,
        configKeyCheckerInterceptor: com.mermela.nearby.data.remote.interceptors.ConfigKeyCheckerInterceptor,
    ): OkHttpClient {
        return baseClient.newBuilder()
            .addInterceptor(authInterceptor)
            .addInterceptor(appDialogInterceptor)
            .addInterceptor(configKeyCheckerInterceptor)
            .authenticator(tokenAuthenticator)
            .build()
    }

    @Provides
    @Singleton
    @GoogleRetrofit
    fun provideGoogleRetrofit(@BaseClient okHttpClient: OkHttpClient, json: Json): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl("https://maps.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    @AuthRetrofit
    fun provideAuthRetrofit(@BaseClient okHttpClient: OkHttpClient, json: Json): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    @NearbyRetrofit
    fun provideNearbyRetrofit(@AuthenticatedClient okHttpClient: OkHttpClient, json: Json): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    fun provideDirectionsApiService(@GoogleRetrofit retrofit: Retrofit): DirectionsApiService {
        return retrofit.create(DirectionsApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideAuthApiService(@AuthRetrofit retrofit: Retrofit): AuthApiService {
        return retrofit.create(AuthApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideNearbyApiService(@NearbyRetrofit retrofit: Retrofit): NearbyApiService {
        return retrofit.create(NearbyApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideLocationApiService(@AuthRetrofit retrofit: Retrofit): LocationApiService {
        return retrofit.create(LocationApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideAssistantCollectionsApi(
        @NearbyRetrofit retrofit: Retrofit,
    ): AssistantCollectionsApi {
        return retrofit.create(
            AssistantCollectionsApi::class.java
        )
    }

    @Provides
    @Singleton
    fun provideAssistantTripApi(
        @NearbyRetrofit retrofit: Retrofit,
    ): AssistantTripApi {
        return retrofit.create(
            AssistantTripApi::class.java
        )
    }

    @Provides
    @Singleton
    fun provideAssistantDiscoveryApi(
        @NearbyRetrofit retrofit: Retrofit,
    ): AssistantDiscoveryApi {
        return retrofit.create(
            AssistantDiscoveryApi::class.java
        )
    }

    @Provides
    @Singleton
    fun provideAssistantProfileApi(
        @NearbyRetrofit retrofit: Retrofit,
    ): AssistantProfileApi {
        return retrofit.create(
            AssistantProfileApi::class.java
        )
    }

}

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BaseClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AuthenticatedClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GoogleRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AuthRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NearbyRetrofit
