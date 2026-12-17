package com.ownly.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ownly.app.data.remote.dto.LoginRequestDto
import com.ownly.app.data.remote.dto.RegisterRequestDto
import com.ownly.app.data.remote.dto.ResetPasswordRequestDto
import com.ownly.app.data.repository.ApiResult
import com.ownly.app.data.repository.OwnlyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null,
    val devResetCodeHint: String? = null,
    val resetCodeSent: Boolean = false
)

class AuthViewModel(private val repo: OwnlyRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    val serverUrlFlow = repo.serverUrlFlow

    fun completeOnboarding() {
        viewModelScope.launch { repo.tokenStore.setOnboardingDone() }
    }

    fun saveServerUrl(url: String) {
        viewModelScope.launch {
            repo.tokenStore.setServerBaseUrl(url)
            _state.update { it.copy(infoMessage = "Backend endpoint updated", error = null) }
        }
    }

    fun clearMessages() {
        _state.update { it.copy(error = null, infoMessage = null) }
    }

    fun login(identifier: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (val res = repo.login(LoginRequestDto(identifier.trim(), password, rememberMe))) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun register(
        fullName: String,
        username: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        acceptedTerms: Boolean,
        rememberMe: Boolean
    ) {
        if (password != confirmPassword) {
            _state.update { it.copy(error = "Password and confirm password do not match") }
            return
        }
        if (!acceptedTerms) {
            _state.update { it.copy(error = "You must accept the Privacy Policy and Terms of Service") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            val req = RegisterRequestDto(
                fullName = fullName.trim(),
                username = username.trim(),
                email = email.trim(),
                phoneNumber = phone.trim().ifBlank { null },
                password = password,
                confirmPassword = confirmPassword,
                acceptedTerms = acceptedTerms,
                rememberMe = rememberMe
            )
            when (val res = repo.register(req)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun forgotPassword(email: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (val res = repo.forgotPassword(email.trim())) {
                is ApiResult.Success -> _state.update {
                    it.copy(
                        isLoading = false,
                        resetCodeSent = true,
                        infoMessage = res.data.message,
                        devResetCodeHint = res.data.devResetCode
                    )
                }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun resetPassword(email: String, code: String, newPassword: String, confirmPassword: String, onSuccess: () -> Unit) {
        if (newPassword != confirmPassword) {
            _state.update { it.copy(error = "New password and confirm password do not match") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (val res = repo.resetPassword(ResetPasswordRequestDto(email.trim(), code.trim(), newPassword, confirmPassword))) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            resetCodeSent = false,
                            devResetCodeHint = null,
                            infoMessage = "Password reset successful. You can now sign in."
                        )
                    }
                    onSuccess()
                }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }
}
