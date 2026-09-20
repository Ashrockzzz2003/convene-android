package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiException
import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.AuthChallenge
import com.ashapps.convene.data.model.AuthError
import com.ashapps.convene.data.model.AuthException
import com.ashapps.convene.data.model.AuthLoginResult
import com.ashapps.convene.data.model.User
import com.ashapps.convene.data.remote.AuthApi
import com.ashapps.convene.data.remote.LoginRequest
import com.ashapps.convene.data.remote.SessionCookieJar
import com.ashapps.convene.data.remote.toUser
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpAuthService @Inject constructor(
    private val authApi: AuthApi,
    private val cookieJar: SessionCookieJar,
    private val api: ApiHandler,
) : AuthService {

    override suspend fun login(email: String, password: String): AuthLoginResult {
        return api.runCatching {
            val data = api.unwrap(
                authApi.login(
                    LoginRequest(email = email.trim().lowercase(), password = password),
                ),
            )
            AuthLoginResult.Authenticated(data.user.toUser())
        }
    }

    override suspend fun me(): User? {
        if (!cookieJar.hasSessionCookie()) return null
        return try {
            api.unwrap(authApi.me()).user.toUser()
        } catch (_: ApiException) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    override suspend fun verifyLoginOTP(challenge: AuthChallenge, code: String): User {
        throw AuthException(AuthError.Unknown)
    }

    override suspend fun resendOTP(challenge: AuthChallenge): AuthChallenge {
        throw AuthException(AuthError.Unknown)
    }

    override suspend fun recover(email: String): AuthChallenge {
        throw AuthException(AuthError.Unknown)
    }

    override suspend fun resetPassword(
        challenge: AuthChallenge,
        code: String,
        newPassword: String,
    ) {
        throw AuthException(AuthError.Unknown)
    }
}
