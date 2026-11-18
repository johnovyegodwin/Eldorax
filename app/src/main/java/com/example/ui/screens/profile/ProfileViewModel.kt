package com.example.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.ApiResult
import com.example.data.model.EldoraxConstants
import com.example.data.repository.AuthRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.TranslationRepository
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val email: String = "",
    val displayName: String = "Friend",
    val dialect: String = EldoraxConstants.SUPPORTED_DIALECTS.first(),
    val personaUiId: String = "amara",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val reduceMotion: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val quizSoundEnabled: Boolean = true,
    val cacheSizeBytes: Long = 0L,
    val isSavingProfile: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isChangePasswordOpen: Boolean = false,
    val isChangingPassword: Boolean = false,
    val passwordFieldErrors: Map<String, String> = emptyMap(),
    val passwordError: String? = null,
    val isDeleteConfirmOpen: Boolean = false,
    val isDeletingAccount: Boolean = false
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
    private val translationRepository: TranslationRepository,
    private val prefsRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        displayName = prefs.displayName,
                        dialect = prefs.dialect,
                        personaUiId = prefs.personaIdUi,
                        themeMode = prefs.themeMode,
                        reduceMotion = prefs.reduceMotion,
                        notificationsEnabled = prefs.notificationsEnabled,
                        quizSoundEnabled = prefs.quizSoundEnabled
                    )
                }
            }
        }
        refreshProfile()
        refreshCacheSize()
    }

    fun refreshProfile() {
        val storedEmail = profileRepository.getStoredEmail().orEmpty()
        if (storedEmail.isNotBlank()) {
            _uiState.update { it.copy(email = storedEmail) }
        }
        viewModelScope.launch {
            when (val res = profileRepository.fetchMe()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            email = res.data.email ?: storedEmail,
                            displayName = res.data.profile?.displayName ?: it.displayName,
                            dialect = res.data.profile?.dialect ?: it.dialect,
                            personaUiId = EldoraxConstants.normalizePersonaToUi(res.data.profile?.personaId)
                        )
                    }
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            val size = translationRepository.getCacheSizeBytes()
            _uiState.update { it.copy(cacheSizeBytes = size) }
        }
    }

    fun onDisplayNameChanged(name: String) {
        _uiState.update { it.copy(displayName = name, statusMessage = null, errorMessage = null) }
    }

    fun saveDisplayName() {
        val name = _uiState.value.displayName.trim()
        if (name.length < 2) {
            _uiState.update { it.copy(errorMessage = "Display name must be at least 2 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true, statusMessage = null, errorMessage = null) }
            when (val res = profileRepository.updateProfile(displayName = name)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isSavingProfile = false, statusMessage = "Display name saved.")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSavingProfile = false, errorMessage = res.details.message)
                }
            }
        }
    }

    fun selectDialect(dialect: String) {
        _uiState.update { it.copy(dialect = dialect, statusMessage = null, errorMessage = null) }
        viewModelScope.launch {
            prefsRepository.saveProfilePrefs(displayName = null, dialect = dialect, personaId = null)
            when (val res = profileRepository.updateProfile(dialect = dialect)) {
                is ApiResult.Success -> _uiState.update { it.copy(statusMessage = "Dialect updated to $dialect.") }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.details.message) }
            }
        }
    }

    fun selectPersona(personaUiId: String) {
        _uiState.update { it.copy(personaUiId = personaUiId, statusMessage = null, errorMessage = null) }
        viewModelScope.launch {
            prefsRepository.saveProfilePrefs(displayName = null, dialect = null, personaId = personaUiId)
            when (val res = profileRepository.updateProfile(personaUiId = personaUiId)) {
                is ApiResult.Success -> {
                    val label = EldoraxConstants.PERSONAS.find { it.uiId == personaUiId }?.displayName ?: personaUiId
                    _uiState.update { it.copy(statusMessage = "Demonstrator set to $label.") }
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.details.message) }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setReduceMotion(enabled)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNotificationsEnabled(enabled)
        }
    }

    fun setQuizSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setQuizSoundEnabled(enabled)
        }
    }

    fun clearOfflineCache() {
        viewModelScope.launch {
            translationRepository.clearImageCache()
            val size = translationRepository.getCacheSizeBytes()
            _uiState.update {
                it.copy(cacheSizeBytes = size, statusMessage = "Offline sign image cache cleared.")
            }
        }
    }

    fun setChangePasswordOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isChangePasswordOpen = open,
                passwordFieldErrors = emptyMap(),
                passwordError = null
            )
        }
    }

    fun submitChangePassword(currentPassword: String, newPassword: String) {
        if (currentPassword.isBlank() || newPassword.length < 6) {
            _uiState.update {
                it.copy(passwordError = "Enter your current password and a new password (min 6 chars).")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPassword = true, passwordError = null, passwordFieldErrors = emptyMap()) }
            when (val res = profileRepository.changePassword(currentPassword, newPassword)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            isChangePasswordOpen = false,
                            statusMessage = "Password changed successfully."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            passwordError = res.details.message,
                            passwordFieldErrors = res.details.fieldErrors
                        )
                    }
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    fun setDeleteConfirmOpen(open: Boolean) {
        _uiState.update { it.copy(isDeleteConfirmOpen = open) }
    }

    fun confirmDeleteAccount() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingAccount = true) }
            when (val res = authRepository.deleteAccount()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isDeletingAccount = false, isDeleteConfirmOpen = false) }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isDeletingAccount = false,
                            isDeleteConfirmOpen = false,
                            errorMessage = res.details.message
                        )
                    }
                }
            }
        }
    }

    class Factory(
        private val profileRepository: ProfileRepository,
        private val authRepository: AuthRepository,
        private val translationRepository: TranslationRepository,
        private val prefsRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(profileRepository, authRepository, translationRepository, prefsRepository) as T
        }
    }
}
