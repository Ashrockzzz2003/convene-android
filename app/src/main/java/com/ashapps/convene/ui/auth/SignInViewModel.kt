package com.ashapps.convene.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.AuthChallenge
import com.ashapps.convene.data.model.AuthException
import com.ashapps.convene.data.model.AuthLoginResult
import com.ashapps.convene.data.model.User
import com.ashapps.convene.data.service.AuthService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignInUiState(
    val email: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val showForgotPassword: Boolean = false,
    val pendingChallenge: AuthChallenge? = null,
) {
    val canSubmit: Boolean
        get() = email.contains('@') && password.isNotBlank() && !isSubmitting
}

@HiltViewModel
class SignInViewModel @Inject constructor(
    private val authService: AuthService,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    fun setEmail(value: String) = _uiState.update { it.copy(email = value, errorMessage = null) }
    fun setPassword(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun setForgotPassword(visible: Boolean) =
        _uiState.update { it.copy(showForgotPassword = visible) }

    fun clearChallenge() = _uiState.update { it.copy(pendingChallenge = null) }

    fun login(onAuthenticated: (User) -> Unit = {}) {
        if (!_uiState.value.canSubmit) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                when (
                    val result = authService.login(
                        _uiState.value.email,
                        _uiState.value.password,
                    )
                ) {
                    is AuthLoginResult.Authenticated -> onAuthenticated(result.user)
                    is AuthLoginResult.RequiresOTP ->
                        _uiState.update { it.copy(pendingChallenge = result.challenge) }
                }
            } catch (error: ApiException) {
                _uiState.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (error: AuthException) {
                _uiState.update { it.copy(errorMessage = error.error.userMessage) }
            } catch (_: Exception) {
                _uiState.update { it.copy(errorMessage = "Something went wrong. Please try again.") }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }
}
