package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NearbyApiResponse<T>(
    @SerialName("success") val success: Boolean,
    @SerialName("data") val data: T? = null,
    @SerialName("error") val error: NearbyApiError? = null,
    @SerialName("showAds") val showAds: Boolean = false,
    @SerialName("dialog") val dialog: AppDialogDto? = null
)

@Serializable
data class NearbyApiError(
    @SerialName("code") val code: String,
    /**
     * Server's user-facing string. Newer field — prefer over [message] when present.
     * Falls back to [message] for responses from pre-Phase-2 servers via [userFacing].
     */
    @SerialName("userMessage") val userMessage: String? = null,
    /**
     * Technical detail Scout's server strips in production. Useful for logs and
     * crash-reporter context; never show to end users.
     */
    @SerialName("debugMessage") val debugMessage: String? = null,
    /**
     * Legacy field — still emitted by the server as a deprecated alias of
     * [userMessage]. Kept here so older payloads keep parsing; read via
     * [userFacing] which prefers [userMessage] when both are present.
     */
    @SerialName("message") val message: String,
    @SerialName("details") val details: Map<String, String>? = null,
) {
    /** Message to display to the end user, choosing the newer field when available. */
    val userFacing: String get() = userMessage ?: message
}

@Serializable
data class GoogleAuthRequest(
    @SerialName("idToken") val idToken: String,
    @SerialName("name") val name: String? = null,
    @SerialName("email") val email: String? = null
)

@Serializable
data class RefreshTokenRequest(
    @SerialName("refreshToken") val refreshToken: String
)

@Serializable
data class GuestAuthRequest(
    @SerialName("deviceId") val deviceId: String
)

@Serializable
data class AuthTokensResponse(
    @SerialName("accessToken") val accessToken: String,
    @SerialName("refreshToken") val refreshToken: String,
    @SerialName("expiresIn") val expiresIn: Long,
    @SerialName("tokenType") val tokenType: String = "Bearer",
    @SerialName("user") val user: AuthUserDto? = null
)

@Serializable
data class AuthUserDto(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String? = null,
    @SerialName("displayName") val displayName: String? = null,
    @SerialName("avatarUrl") val avatarUrl: String? = null,
    @SerialName("isGuest") val isGuest: Boolean = false
)

@Serializable
data class PremiumVerifyRequest(
    @SerialName("isPremium") val isPremium: Boolean
)

@Serializable
data class RegisterFcmTokenRequest(
    @SerialName("token") val token: String,
    @SerialName("deviceName") val deviceName: String? = null,
    @SerialName("platform") val platform: String = "android"
)

@Serializable
data class RegisterFcmTokenResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("message") val message: String
)

@Serializable
data class DeleteAccountResponse(
    @SerialName("success") val success: Boolean
)

@Serializable
data class LandingResponse(
    @SerialName("status") val status: String = "ok"
)

@Serializable
data class UserResponse(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String? = null,
    @SerialName("displayName") val displayName: String? = null,
    @SerialName("avatarUrl") val avatarUrl: String? = null,
    @SerialName("isPremium") val isPremium: Boolean = false,
    @SerialName("createdAt") val createdAt: String? = null,
    @SerialName("updatedAt") val updatedAt: String? = null
)

@Serializable
data class SubmitFeedbackRequest(
    @SerialName("message") val message: String
)

@Serializable
data class SubmitFeedbackResponse(
    @SerialName("id") val id: String,
    @SerialName("createdAt") val createdAt: String
)
