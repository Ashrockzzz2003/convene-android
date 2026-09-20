package com.ashapps.convene.api

/**
 * Normalized API failure for the whole app.
 * Prefer [kind] (+ HTTP status) over [code] — ACL/auth often reuse DEF_INTERNAL.
 */
sealed class ApiFailure {
    abstract val httpStatus: Int?
    abstract val kind: ApiErrorKind?
    abstract val code: ApiErrorCode?
    abstract val serverMessage: String?
    abstract val userMessage: String

    data class Validation(
        override val httpStatus: Int? = 400,
        override val kind: ApiErrorKind? = ApiErrorKind.InvalidRequest,
        override val code: ApiErrorCode? = ApiErrorCode.InvalidReq,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "Check your input and try again.",
    ) : ApiFailure()

    data class Unauthorized(
        override val httpStatus: Int? = 401,
        override val kind: ApiErrorKind? = ApiErrorKind.Unauthorized,
        override val code: ApiErrorCode? = null,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "Your session expired. Sign in again.",
    ) : ApiFailure()

    data class AuthFailed(
        override val httpStatus: Int? = 401,
        override val kind: ApiErrorKind? = ApiErrorKind.AuthFailed,
        override val code: ApiErrorCode? = ApiErrorCode.InvalidCredentials,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "The email or password you entered is incorrect.",
    ) : ApiFailure()

    data class Forbidden(
        override val httpStatus: Int? = 403,
        override val kind: ApiErrorKind? = ApiErrorKind.Forbidden,
        override val code: ApiErrorCode? = null,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "You don’t have permission to do that.",
    ) : ApiFailure()

    data class NotFound(
        override val httpStatus: Int? = 404,
        override val kind: ApiErrorKind? = ApiErrorKind.NotExist,
        override val code: ApiErrorCode? = ApiErrorCode.ResourceNotFound,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "We couldn’t find that.",
    ) : ApiFailure()

    data class Conflict(
        override val httpStatus: Int? = 422,
        override val kind: ApiErrorKind? = ApiErrorKind.Exist,
        override val code: ApiErrorCode? = null,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "That action can’t be completed right now.",
    ) : ApiFailure()

    data class Unavailable(
        override val httpStatus: Int? = 503,
        override val kind: ApiErrorKind? = ApiErrorKind.ServiceUnavailable,
        override val code: ApiErrorCode? = null,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "Convene is temporarily unavailable. Try again shortly.",
    ) : ApiFailure()

    data class Timeout(
        override val httpStatus: Int? = 504,
        override val kind: ApiErrorKind? = ApiErrorKind.Timeout,
        override val code: ApiErrorCode? = null,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "That took too long. Try again.",
    ) : ApiFailure()

    data class Server(
        override val httpStatus: Int? = 500,
        override val kind: ApiErrorKind? = ApiErrorKind.Internal,
        override val code: ApiErrorCode? = ApiErrorCode.DefInternal,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "Something went wrong on our side. Try again.",
    ) : ApiFailure()

    data class Network(
        override val httpStatus: Int? = null,
        override val kind: ApiErrorKind? = null,
        override val code: ApiErrorCode? = null,
        override val serverMessage: String? = null,
        override val userMessage: String = "We couldn’t reach Convene. Check your connection and try again.",
    ) : ApiFailure()

    data class Unknown(
        override val httpStatus: Int? = null,
        override val kind: ApiErrorKind? = null,
        override val code: ApiErrorCode? = null,
        override val serverMessage: String? = null,
        override val userMessage: String = serverMessage
            ?: "Something went wrong. Please try again.",
    ) : ApiFailure()

    val isSessionExpired: Boolean
        get() = this is Unauthorized || kind == ApiErrorKind.Unauthorized

    val isCredentialFailure: Boolean
        get() = this is AuthFailed ||
            kind == ApiErrorKind.AuthFailed ||
            code == ApiErrorCode.InvalidCredentials
}

class ApiException(val failure: ApiFailure) : Exception(failure.userMessage)
