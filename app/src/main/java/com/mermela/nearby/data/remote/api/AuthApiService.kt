package com.mermela.nearby.data.remote.api

import com.mermela.nearby.data.remote.dto.nearby.*
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {

    @POST("auth/google")
    suspend fun loginWithGoogle(
        @Body request: GoogleAuthRequest
    ): NearbyApiResponse<AuthTokensResponse>

    @POST("auth/guest")
    suspend fun guestAuth(
        @Body request: GuestAuthRequest
    ): NearbyApiResponse<AuthTokensResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequest
    ): NearbyApiResponse<AuthTokensResponse>

    @POST("auth/logout")
    suspend fun logout(
        @Body request: RefreshTokenRequest
    ): retrofit2.Response<Unit>
}
