package com.ashapps.convene.data.model

import java.util.UUID

enum class AuthChallengePurpose {
    FirstLogin,
    PasswordReset,
}

data class AuthChallenge(
    val id: String = UUID.randomUUID().toString(),
    val email: String,
    val purpose: AuthChallengePurpose,
    val expiresAtMillis: Long = System.currentTimeMillis() + 10 * 60 * 1_000,
)

sealed interface AuthLoginResult {
    data class Authenticated(val user: User) : AuthLoginResult
    data class RequiresOTP(val challenge: AuthChallenge) : AuthLoginResult
}

enum class AuthError(val userMessage: String) {
    InvalidCredentials("The email or password you entered is incorrect."),
    InvalidOTP("That verification code is incorrect. Try 123456 in the mock app."),
    ExpiredOTP("That verification code has expired. Request a new one."),
    PasswordTooShort("Your password must be at least 8 characters."),
    Network("We couldn't reach Convene. Check your connection and try again."),
    Unknown("Something went wrong. Please try again."),
}

class AuthException(val error: AuthError) : Exception(error.userMessage)
