package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.AuthChallenge
import com.ashapps.convene.data.model.AuthChallengePurpose
import com.ashapps.convene.data.model.AuthError
import com.ashapps.convene.data.model.AuthException
import com.ashapps.convene.data.model.AuthLoginResult
import com.ashapps.convene.data.model.OrgMembership
import com.ashapps.convene.data.model.User
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.access.AccessRules.OrgSlug
import javax.inject.Inject
import javax.inject.Singleton

interface AuthService {
    suspend fun login(email: String, password: String): AuthLoginResult
    suspend fun me(): User?
    suspend fun verifyLoginOTP(challenge: AuthChallenge, code: String): User
    suspend fun resendOTP(challenge: AuthChallenge): AuthChallenge
    suspend fun recover(email: String): AuthChallenge
    suspend fun resetPassword(challenge: AuthChallenge, code: String, newPassword: String)
}

@Singleton
class MockAuthService @Inject constructor() : AuthService {
    override suspend fun login(email: String, password: String): AuthLoginResult {
        DebugMockLatency.maybeDelay(50)
        val normalized = email.trim().lowercase()
        if (normalized == "firsttime@example.com") {
            return AuthLoginResult.RequiresOTP(
                AuthChallenge(email = normalized, purpose = AuthChallengePurpose.FirstLogin),
            )
        }
        if (password == "wrong") {
            throw AuthException(AuthError.InvalidCredentials)
        }
        return AuthLoginResult.Authenticated(mockUserFor(normalized))
    }

    override suspend fun me(): User? = null

    override suspend fun verifyLoginOTP(challenge: AuthChallenge, code: String): User {
        DebugMockLatency.maybeDelay(50)
        validate(challenge, code)
        return mockUserFor(challenge.email)
    }

    override suspend fun resendOTP(challenge: AuthChallenge): AuthChallenge {
        DebugMockLatency.maybeDelay(50)
        return AuthChallenge(email = challenge.email, purpose = challenge.purpose)
    }

    override suspend fun recover(email: String): AuthChallenge {
        DebugMockLatency.maybeDelay(50)
        return AuthChallenge(
            email = email.trim().lowercase(),
            purpose = AuthChallengePurpose.PasswordReset,
        )
    }

    override suspend fun resetPassword(
        challenge: AuthChallenge,
        code: String,
        newPassword: String,
    ) {
        DebugMockLatency.maybeDelay(50)
        validate(challenge, code)
        if (newPassword.length < 8) throw AuthException(AuthError.PasswordTooShort)
    }

    private fun validate(challenge: AuthChallenge, code: String) {
        if (challenge.expiresAtMillis < System.currentTimeMillis()) {
            throw AuthException(AuthError.ExpiredOTP)
        }
        if (code != "123456") throw AuthException(AuthError.InvalidOTP)
    }

    companion object {
        fun mockUserFor(email: String): User {
            val normalized = email.trim().lowercase()
            return when (normalized) {
                "transport@example.com" -> User(
                    email = normalized,
                    memberships = listOf(
                        OrgMembership(
                            orgId = OrgCatalog.bySlug.getValue(OrgSlug.Transport),
                            orgSlug = "transport",
                            role = "admin",
                        ),
                    ),
                )
                "guest@example.com" -> User(email = normalized)
                "finance-member@example.com" -> User(
                    email = normalized,
                    memberships = listOf(
                        OrgMembership(
                            orgId = OrgCatalog.bySlug.getValue(OrgSlug.Finance),
                            orgSlug = "finance",
                            role = "member",
                        ),
                    ),
                )
                else -> User(
                    email = normalized,
                    isPlatformAdministrator = true,
                )
            }
        }
    }
}
