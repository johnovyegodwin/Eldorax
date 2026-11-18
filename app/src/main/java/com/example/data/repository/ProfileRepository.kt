package com.example.data.repository

import com.example.data.local.EldoraxDatabase
import com.example.data.local.SecureTokenStorage
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.*
import com.example.data.remote.EldoraxApiService
import com.example.data.remote.safeApiCall
import kotlinx.coroutines.flow.Flow

class ProfileRepository(
    private val api: EldoraxApiService,
    private val prefsRepo: UserPreferencesRepository,
    private val tokenStorage: SecureTokenStorage,
    private val database: EldoraxDatabase
) {
    val localPracticedCountFlow: Flow<Int> = database.localActivityDao().observeTotalCount()
    val localActivitiesFlow = database.localActivityDao().observeAll()

    fun getStoredEmail(): String? = tokenStorage.getUserEmail()

    suspend fun fetchMe(): ApiResult<MeResponse> {
        val result = safeApiCall { api.getMe() }
        if (result is ApiResult.Success) {
            val profile = result.data.profile
            if (profile != null) {
                prefsRepo.saveProfilePrefs(
                    displayName = profile.displayName,
                    dialect = profile.dialect,
                    personaId = EldoraxConstants.normalizePersonaToUi(profile.personaId)
                )
            }
        }
        return result
    }

    suspend fun updateProfile(
        displayName: String? = null,
        dialect: String? = null,
        personaUiId: String? = null
    ): ApiResult<Unit> {
        val cleanName = displayName?.trim()?.takeIf { it.isNotEmpty() }
        val apiPersona = personaUiId?.let { EldoraxConstants.personaUiToApi(it) }
        val result = safeApiCall {
            api.patchMe(
                PatchMeRequest(
                    displayName = cleanName,
                    dialect = dialect,
                    personaId = apiPersona
                )
            )
        }
        if (result is ApiResult.Success) {
            prefsRepo.saveProfilePrefs(
                displayName = cleanName,
                dialect = dialect,
                personaId = personaUiId?.let { EldoraxConstants.normalizePersonaToUi(it) }
            )
        }
        return result
    }

    suspend fun fetchStats(): ApiResult<MeStatsResponse> {
        return safeApiCall { api.getMeStats() }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): ApiResult<Unit> {
        return safeApiCall {
            api.changePassword(
                ChangePasswordRequest(
                    currentPassword = currentPassword,
                    newPassword = newPassword
                )
            )
        }
    }
}
