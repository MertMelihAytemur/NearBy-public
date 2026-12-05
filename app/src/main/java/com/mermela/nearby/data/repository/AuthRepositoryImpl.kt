package com.mermela.nearby.data.repository

import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.local.TokenManager
import com.mermela.nearby.data.remote.api.AuthApiService
import com.mermela.nearby.data.remote.dto.nearby.GoogleAuthRequest
import com.mermela.nearby.data.remote.dto.nearby.GuestAuthRequest
import com.mermela.nearby.data.subscription.SubscriptionManager
import com.mermela.nearby.domain.repository.AuthRepository
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.interfaces.LogInCallback
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.PurchasesError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Real implementation of AuthRepository connected to Ktor backend.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val tokenManager: TokenManager,
    private val apiService: AuthApiService,
    private val savedPlaceDao: com.mermela.nearby.data.db.dao.SavedPlaceDao,
    private val subscriptionManager: SubscriptionManager,
    private val crashReporter: CrashReporter,
    private val sessionEvents: com.mermela.nearby.core.auth.SessionEvents,
) : AuthRepository {

    override val isAuthenticated: Flow<Boolean> = tokenManager.isLoggedIn
    override val hasSession: Flow<Boolean> = tokenManager.hasSession
    override val isGuest: Flow<Boolean> = tokenManager.isGuest
    override val userName: Flow<String?> = tokenManager.userName
    override val userEmail: Flow<String?> = tokenManager.userEmail
    override val userPhotoUrl: Flow<String?> = tokenManager.userPhotoUrl

    override suspend fun loginGoogle(idToken: String, name: String?, email: String?, photoUrl: String?): Result<Unit> {
        return try {
            val response = apiService.loginWithGoogle(
                GoogleAuthRequest(idToken = idToken, name = name, email = email)
            )

            if (response.success && response.data != null) {
                val authData = response.data
                tokenManager.saveTokens(
                    accessToken = authData.accessToken,
                    refreshToken = authData.refreshToken,
                    isGuest = false
                )
                // Prefer backend avatarUrl, fallback to Google's photoUrl
                val finalPhotoUrl = authData.user?.avatarUrl ?: photoUrl
                val serverUserId = authData.user?.id
                tokenManager.saveUserInfo(
                    name = authData.user?.displayName ?: name,
                    email = authData.user?.email ?: email,
                    photoUrl = finalPhotoUrl,
                    userId = serverUserId
                )
                
                // Identify user in RevenueCat so webhook app_user_id matches server userId
                if (serverUserId != null) {
                    try {
                        Purchases.sharedInstance.logIn(
                            serverUserId,
                            object : LogInCallback {
                                override fun onReceived(customerInfo: CustomerInfo, created: Boolean) {
                                    Timber.d("RevenueCat logIn success: userId=$serverUserId, created=$created")
                                    subscriptionManager.refreshSubscriptionStatus()
                                }
                                override fun onError(error: PurchasesError) {
                                    Timber.e("RevenueCat logIn error: ${error.message}")
                                    crashReporter.recordHandledException(
                                        throwable = IllegalStateException(error.message),
                                        source = "AuthRepositoryImpl.loginGoogle.revenueCatLogin",
                                        extras = mapOf("user_id" to serverUserId)
                                    )
                                }
                            }
                        )
                    } catch (e: Exception) {
                        Timber.e(e, "RevenueCat logIn failed")
                        crashReporter.recordHandledException(
                            throwable = e,
                            source = "AuthRepositoryImpl.loginGoogle.revenueCatLogin",
                            extras = mapOf("user_id" to serverUserId)
                        )
                    }
                }
                
                Result.success(Unit)
            } else {
                crashReporter.recordHandledException(
                    throwable = IllegalStateException(response.error?.userFacing ?: "Login failed"),
                    source = "AuthRepositoryImpl.loginGoogle"
                )
                Result.failure(Exception(response.error?.userFacing ?: "Login failed"))
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "AuthRepositoryImpl.loginGoogle"
            )
            Result.failure(e)
        }
    }

    override suspend fun createGuestSession(): Result<Unit> {
        return try {
            val deviceId = tokenManager.getOrCreateDeviceId()
            val response = apiService.guestAuth(GuestAuthRequest(deviceId = deviceId))
            if (response.success && response.data != null) {
                val authData = response.data
                tokenManager.saveTokens(
                    accessToken = authData.accessToken,
                    refreshToken = authData.refreshToken,
                    isGuest = true
                )
                tokenManager.saveUserInfo(
                    name = null,
                    email = authData.user?.email,
                    photoUrl = null,
                    userId = authData.user?.id
                )
                Result.success(Unit)
            } else {
                crashReporter.recordHandledException(
                    throwable = IllegalStateException(response.error?.userFacing ?: "Guest sign-in failed"),
                    source = "AuthRepositoryImpl.createGuestSession"
                )
                Result.failure(Exception(response.error?.userFacing ?: "Guest sign-in failed"))
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "AuthRepositoryImpl.createGuestSession"
            )
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        try {
            val token = tokenManager.refreshToken.first()
            if (!token.isNullOrEmpty()) {
                apiService.logout(com.mermela.nearby.data.remote.dto.nearby.RefreshTokenRequest(token))
            }
        } catch (e: Exception) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "AuthRepositoryImpl.logout.apiLogout"
            )
        }
        
        // Reset RevenueCat to anonymous user
        try {
            Purchases.sharedInstance.logOut()
            Timber.d("RevenueCat logOut success")
        } catch (e: Exception) {
            Timber.e(e, "RevenueCat logOut failed")
            crashReporter.recordHandledException(
                throwable = e,
                source = "AuthRepositoryImpl.logout.revenueCatLogout"
            )
        }
        
        tokenManager.clearTokens()
        savedPlaceDao.clearAll()
    }

    override suspend fun performTokenRefresh(): Boolean {
        return try {
            val refreshToken = tokenManager.refreshToken.first()
            if (refreshToken.isNullOrEmpty()) {
                crashReporter.log("auth: refresh requested but no refresh token stored")
                return false
            }

            val response = apiService.refreshToken(
                com.mermela.nearby.data.remote.dto.nearby.RefreshTokenRequest(refreshToken)
            )

            if (response.success && response.data != null) {
                val authData = response.data
                tokenManager.saveTokens(
                    accessToken = authData.accessToken,
                    refreshToken = authData.refreshToken,
                    isGuest = authData.user?.isGuest ?: false
                )
                true
            } else {
                crashReporter.recordHandledException(
                    throwable = IllegalStateException("Refresh endpoint returned unsuccessful response"),
                    source = "AuthRepositoryImpl.performTokenRefresh.unsuccessful"
                )
                false
            }
        } catch (e: retrofit2.HttpException) {
            // Definitive auth failure: the refresh token itself was rejected
            // (invalid / expired / revoked). Clear the session so the auth gate
            // routes to login instead of leaving the user stuck on repeat 401s.
            // Transient failures (network/5xx) fall through to the catch below
            // and KEEP the session so a flaky network never logs the user out.
            if (e.code() == 401) {
                crashReporter.log("auth: refresh rejected (401), session expired - clearing")
                runCatching { tokenManager.clearTokens() }
                sessionEvents.notifyExpired()
            }
            crashReporter.recordHandledException(
                throwable = e,
                source = "AuthRepositoryImpl.performTokenRefresh"
            )
            false
        } catch (e: Exception) {
            crashReporter.recordHandledException(
                throwable = e,
                source = "AuthRepositoryImpl.performTokenRefresh"
            )
            false
        }
    }
}
