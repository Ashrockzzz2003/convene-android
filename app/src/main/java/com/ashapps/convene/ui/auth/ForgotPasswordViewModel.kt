package com.ashapps.convene.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.AuthChallenge
import com.ashapps.convene.data.model.AuthException
import com.ashapps.convene.data.service.AuthService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ForgotPasswordStep { Email, Reset, Complete }

data class ForgotPasswordUiState(
    val email: String = "",
    val code: String = "",
    val newPassword: String = "",
    val challenge: AuthChallenge? = null,
    val step: ForgotPasswordStep = ForgotPasswordStep.Email,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
) {
    val canRecover get() = email.contains('@') && !isSubmitting
    val canReset get() = code.length == 6 && newPassword.length >= 8 && !isSubmitting
}

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val authService: AuthService,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun setInitialEmail(email: String) {
        if (_uiState.value.email.isBlank()) _uiState.update { it.copy(email = email) }
    }
    fun setEmail(value: String) = _uiState.update { it.copy(email = value, errorMessage = null) }
    fun setCode(value: String) = _uiState.update {
        it.copy(code = value.filter(Char::isDigit).take(6), errorMessage = null)
    }
    fun setNewPassword(value: String) =
        _uiState.update { it.copy(newPassword = value, errorMessage = null) }

    fun recover() {
        if (!_uiState.value.canRecover) return
        viewModelScope.launch {
            submitting {
                val challenge = authService.recover(_uiState.value.email)
                _uiState.update {
                    it.copy(challenge = challenge, step = ForgotPasswordStep.Reset)
                }
            }
        }
    }

    fun resetPassword() {
        val state = _uiState.value
        val challenge = state.challenge ?: return
        if (!state.canReset) return
        viewModelScope.launch {
            submitting {
                authService.resetPassword(challenge, _uiState.value.code, _uiState.value.newPassword)
                _uiState.update { it.copy(step = ForgotPasswordStep.Complete) }
            }
        }
    }

    private suspend fun submitting(block: suspend () -> Unit) {
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        try {
            block()
        } catch (error: AuthException) {
            _uiState.update { it.copy(errorMessage = error.error.userMessage) }
        } finally {
            _uiState.update { it.copy(isSubmitting = false) }
        }
    }
}
