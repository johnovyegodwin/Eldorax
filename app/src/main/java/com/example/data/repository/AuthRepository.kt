package com.example.data.repository

import android.content.Context
import com.example.data.local.EldoraxDatabase
import com.example.data.local.SecureTokenStorage
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.*
import com.example.data.remote.EldoraxApiService
import com.example.data.remote.safeApiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed class SignupOutcome {
    data class Authenticated(val email: String?, val displayName: String?) : SignupOutcome()
    data class NeedsEmailConfirmation(val message: String) : SignupOutcome()
}

class AuthRepository(
    private val context: Context,
    private val api: EldoraxApiService,
    private val tokenStorage: SecureTokenStorage,
    private val prefsRepo: UserPreferencesRepository,
    private val database: EldoraxDatabase
) {
    val isAuthenticated = tokenStorage.isAuthenticated
    val sessionExpiredEvent = tokenStorage.sessionExpiredEvent

    fun consumeSessionExpired() = tokenStorage.consumeSessionExpired()

    suspend fun signup(
        email: String,
        password: String,
        displayName: String
    ): ApiResult<SignupOutcome> {
        val result = safeApiCall {
            api.signup(SignupRequest(email = email.trim(), password = password, displayName = displayName.trim()))
        }
        return when (result) {
            is ApiResult.Error -> result
            is ApiResult.Success -> {
                val body = result.data
                val access = body.session?.accessToken ?: body.accessToken
                val refresh = body.session?.refreshToken ?: body.refreshToken
                if (access.isNullOrBlank()) {
                    ApiResult.Success(
                        SignupOutcome.NeedsEmailConfirmation(
                            body.message ?: "Account created! Please check your email inbox to verify your address before signing in."
                        )
                    )
                } else {
                    val userEmail = body.user?.email ?: email.trim()
                    val name = body.user?.displayName ?: body.user?.displayNameSnake ?: displayName.trim()
                    tokenStorage.saveSession(access, refresh, body.user?.id, userEmail)
                    prefsRepo.saveProfilePrefs(displayName = name, dialect = null, personaId = null)
                    ApiResult.Success(SignupOutcome.Authenticated(userEmail, name))
                }
            }
        }
    }

    suspend fun login(email: String, password: String): ApiResult<Unit> {
        val result = safeApiCall {
            api.login(LoginRequest(email = email.trim(), password = password))
        }
        return when (result) {
            is ApiResult.Error -> result
            is ApiResult.Success -> {
                val body = result.data
                val access = body.session?.accessToken ?: body.accessToken
                val refresh = body.session?.refreshToken ?: body.refreshToken
                if (access.isNullOrBlank()) {
                    ApiResult.Error(
                        ApiErrorDetails(
                            statusCode = 401,
                            message = "Login did not return an access token. Please verify your email or try again."
                        )
                    )
                } else {
                    val userEmail = body.user?.email ?: email.trim()
                    val name = body.user?.displayName ?: body.user?.displayNameSnake
                    tokenStorage.saveSession(access, refresh, body.user?.id, userEmail)
                    if (!name.isNullOrBlank()) {
                        prefsRepo.saveProfilePrefs(displayName = name, dialect = null, personaId = null)
                    }
                    ApiResult.Success(Unit)
                }
            }
        }
    }

    suspend fun requestPasswordReset(email: String): ApiResult<Unit> {
        return safeApiCall {
            api.passwordReset(PasswordResetRequest(email = email.trim()))
        }
    }

    suspend fun logout() {
        val refresh = tokenStorage.getRefreshToken()
        runCatching {
            safeApiCall { api.logout(LogoutRequest(refreshToken = refresh)) }
        }
        tokenStorage.clearTokens(expired = false)
        prefsRepo.clearUserProfileKeepDeviceSettings()
    }

    suspend fun deleteAccount(): ApiResult<Unit> {
        val result = safeApiCall { api.deleteAccount() }
        if (result is ApiResult.Success) {
            wipeAllLocalData()
        }
        return result
    }

    suspend fun wipeAllLocalData() = withContext(Dispatchers.IO) {
        tokenStorage.clearTokens(expired = false)
        prefsRepo.clearUserProfileKeepDeviceSettings()
        database.cachedSignDao().clearAll()
        database.cachedWordDao().clearAll()
        database.localActivityDao().clearAll()
        File(context.filesDir, "sign_cache").deleteRecursively()
    }
}
