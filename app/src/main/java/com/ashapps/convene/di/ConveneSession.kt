package com.ashapps.convene.di

import com.ashapps.convene.data.model.User
import com.ashapps.convene.data.remote.SessionCookieJar
import com.ashapps.convene.data.service.AuthService
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

@Singleton
class ConveneSession @Inject constructor(
    private val authService: Provider<AuthService>,
    private val cookieJar: SessionCookieJar,
) {
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()
    val isAuthenticated = currentUser.map { it != null }

    private val _restoring = MutableStateFlow(false)
    val restoring: StateFlow<Boolean> = _restoring.asStateFlow()

    fun handleSignedIn(user: User) {
        _currentUser.value = user
    }

    /**
     * Drops the in-memory user so UI returns to welcome.
     * Cookies are cleared separately via [discardCredentials] after Activity ViewModels
     * are torn down — otherwise in-flight desk loads get cancelled mid-request.
     */
    fun signOut() {
        _currentUser.value = null
    }

    fun discardCredentials() {
        cookieJar.clear()
    }

    suspend fun restoreSession() {
        _restoring.value = true
        try {
            val user = authService.get().me()
            if (user != null) {
                _currentUser.value = user
            } else if (cookieJar.hasSessionCookie()) {
                // Stale / rejected cookie — drop so we don't keep sending it.
                cookieJar.clear()
            }
        } finally {
            _restoring.value = false
        }
    }
}
