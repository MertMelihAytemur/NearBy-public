package com.mermela.nearby.domain.repository

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun loginGoogle(idToken: String, name: String?, email: String?, photoUrl: String? = null): Result<Unit>
    suspend fun createGuestSession(): Result<Unit>
    suspend fun logout()
    suspend fun performTokenRefresh(): Boolean
    val isAuthenticated: Flow<Boolean>
    val hasSession: Flow<Boolean>
    val isGuest: Flow<Boolean>
    val userName: Flow<String?>
    val userEmail: Flow<String?>
    val userPhotoUrl: Flow<String?>
}
