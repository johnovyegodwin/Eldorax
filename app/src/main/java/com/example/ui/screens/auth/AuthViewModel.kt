package com.example.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ApiResult
import com.example.data.repository.AuthRepository
import com.example.data.repository.SignupOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    CREATE_ACCOUNT,
    FORGOT_PASSWORD
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val bannerMessage: String? = null,
    val bannerIsPositive: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap()
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionExpiredEvent.collect { expired ->
                if (expired) {
                    _uiState.update {
                        it.copy(
                            bannerMessage = "Your session expired. Please sign in again to continue.",
                            bannerIsPositive = false
                        )
                    }
                    authRepository.consumeSessionExpired()
                }
            }
        }
    }

    fun setMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                errorMessage = null,
                fieldErrors = emptyMap(),
                bannerMessage = if (mode == AuthMode.SIGN_IN) it.bannerMessage else null
            )
        }
    }

    fun onDisplayNameChanged(value: String) {
        _uiState.update {
            it.copy(
                displayName = value,
                fieldErrors = it.fieldErrors - "displayName",
                errorMessage = null
            )
        }
    }

    fun onEmailChanged(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                fieldErrors = it.fieldErrors - "email",
                errorMessage = null
            )
        }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                fieldErrors = it.fieldErrors - "password",
                errorMessage = null
            )
        }
    }

    fun submit() {
        val state = _uiState.value
        val localErrors = mutableMapOf<String, String>()
        if (state.email.trim().isEmpty() || !state.email.contains("@")) {
            localErrors["email"] = "Please enter a valid email address."
        }
        if (state.mode != AuthMode.FORGOT_PASSWORD && state.password.length < 6) {
            localErrors["password"] = "Password must be at least 6 characters."
        }
        if (state.mode == AuthMode.CREATE_ACCOUNT && state.displayName.trim().length < 2) {
            localErrors["displayName"] = "Please enter your display name."
        }
        if (localErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = localErrors) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap(), bannerMessage = null) }
            when (state.mode) {
                AuthMode.SIGN_IN -> {
                    when (val res = authRepository.login(state.email, state.password)) {
                        is ApiResult.Success -> _uiState.update { it.copy(isLoading = false) }
                        is ApiResult.Error -> _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = res.details.message,
                                fieldErrors = res.details.fieldErrors
                            )
                        }
                    }
                }
                AuthMode.CREATE_ACCOUNT -> {
                    when (val res = authRepository.signup(state.email, state.password, state.displayName)) {
                        is ApiResult.Success -> {
                            when (val outcome = res.data) {
                                is SignupOutcome.Authenticated -> {
                                    _uiState.update { it.copy(isLoading = false) }
                                }
                                is SignupOutcome.NeedsEmailConfirmation -> {
                                    _uiState.update {
                                        it.copy(
                                            isLoading = false,
                                            mode = AuthMode.SIGN_IN,
                                            password = "",
                                            bannerMessage = outcome.message,
                                            bannerIsPositive = true
                                        )
                                    }
                                }
                            }
                        }
                        is ApiResult.Error -> _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = res.details.message,
                                fieldErrors = res.details.fieldErrors
                            )
                        }
                    }
                }
                AuthMode.FORGOT_PASSWORD -> {
                    when (val res = authRepository.requestPasswordReset(state.email)) {
                        is ApiResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    mode = AuthMode.SIGN_IN,
                                    bannerMessage = "Password reset instructions were sent to ${state.email.trim()}.",
                                    bannerIsPositive = true
                                )
                            }
                        }
                        is ApiResult.Error -> _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = res.details.message,
                                fieldErrors = res.details.fieldErrors
                            )
                        }
                    }
                }
            }
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
