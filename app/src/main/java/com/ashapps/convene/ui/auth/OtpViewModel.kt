package com.ashapps.convene.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.AuthChallenge
import com.ashapps.convene.data.model.AuthException
import com.ashapps.convene.data.model.User
import com.ashapps.convene.data.service.AuthService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OtpUiState(
    val code: String = "",
    val isSubmitting: Boolean = false,
    val isResending: Boolean = false,
    val errorMessage: String? = null,
) {
    val canSubmit: Boolean get() = code.length == 6 && !isSubmitting
}

@HiltViewModel
class OtpViewModel @Inject constructor(
    private val authService: AuthService,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OtpUiState())
    val uiState: StateFlow<OtpUiState> = _uiState.asStateFlow()

    fun setCode(value: String) = _uiState.update {
        it.copy(code = value.filter(Char::isDigit).take(6), errorMessage = null)
    }

    fun verify(challenge: AuthChallenge, onVerified: (User) -> Unit = {}) {
        if (!_uiState.value.canSubmit) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                onVerified(authService.verifyLoginOTP(challenge, _uiState.value.code))
            } catch (error: AuthException) {
                _uiState.update { it.copy(errorMessage = error.error.userMessage) }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun resend(challenge: AuthChallenge, onResent: (AuthChallenge) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isResending = true, errorMessage = null) }
            try {
                onResent(authService.resendOTP(challenge))
            } catch (error: AuthException) {
                _uiState.update { it.copy(errorMessage = error.error.userMessage) }
            } finally {
                _uiState.update { it.copy(isResending = false) }
            }
        }
    }
}
