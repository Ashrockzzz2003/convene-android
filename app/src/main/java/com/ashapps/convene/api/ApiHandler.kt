package com.ashapps.convene.api

import com.ashapps.convene.data.remote.ApiEnvelope
import com.ashapps.convene.data.remote.ApiErrorBody
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response

/**
 * Shared unwrap + error mapping for every Retrofit envelope call.
 * Parallel to [com.ashapps.convene.access.AccessRules]: one place to keep in sync with backend.
 */
@Singleton
class ApiHandler @Inject constructor(
    private val json: Json,
) {

    fun <T> unwrap(response: Response<ApiEnvelope<T>>): T {
        if (response.isSuccessful) {
            val body = response.body()
            body?.error?.let { throw ApiException(mapFailure(response.code(), it)) }
            return body?.data
                ?: throw ApiException(
                    ApiFailure.Unknown(
                        httpStatus = response.code(),
                        serverMessage = "Empty response from server.",
                    ),
                )
        }
        val apiError = parseErrorBody(response.errorBody()?.string())
        throw ApiException(mapFailure(response.code(), apiError))
    }

    fun wrap(throwable: Throwable): ApiException {
        // Never turn cooperative cancellation into a user-facing API error.
        if (throwable is CancellationException) throw throwable
        return when (throwable) {
            is ApiException -> throwable
            is IOException -> ApiException(ApiFailure.Network(serverMessage = throwable.message))
            else -> ApiException(
                ApiFailure.Unknown(serverMessage = throwable.message),
            )
        }
    }

    suspend fun <T> runCatching(block: suspend () -> T): T {
        return try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            throw wrap(error)
        }
    }

    private fun parseErrorBody(raw: String?): ApiErrorBody? {
        if (raw.isNullOrBlank()) return null
        return try {
            json.decodeFromString(ApiErrorEnvelope.serializer(), raw).error
        } catch (_: Exception) {
            try {
                json.decodeFromString(ApiErrorBody.serializer(), raw)
            } catch (_: Exception) {
                null
            }
        }
    }

    companion object {
        fun mapFailure(httpStatus: Int, error: ApiErrorBody?): ApiFailure {
            val kind = ApiErrorKind.fromWire(error?.type)
            val code = ApiErrorCode.fromWire(error?.code)
            val message = error?.resolvedMessage

            when (kind) {
                ApiErrorKind.AuthFailed ->
                    return ApiFailure.AuthFailed(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code ?: ApiErrorCode.InvalidCredentials,
                        serverMessage = message,
                    )
                ApiErrorKind.Unauthorized ->
                    return ApiFailure.Unauthorized(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code,
                        serverMessage = message,
                    )
                ApiErrorKind.Forbidden ->
                    return ApiFailure.Forbidden(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code,
                        serverMessage = message,
                    )
                ApiErrorKind.NotExist ->
                    return ApiFailure.NotFound(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code ?: ApiErrorCode.ResourceNotFound,
                        serverMessage = message,
                    )
                ApiErrorKind.Exist, ApiErrorKind.NotActive ->
                    return ApiFailure.Conflict(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code,
                        serverMessage = message,
                    )
                ApiErrorKind.Invalid,
                ApiErrorKind.Validation,
                ApiErrorKind.InvalidRequest,
                ->
                    return ApiFailure.Validation(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code ?: ApiErrorCode.InvalidReq,
                        serverMessage = message,
                    )
                ApiErrorKind.ServiceUnavailable ->
                    return ApiFailure.Unavailable(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code,
                        serverMessage = message,
                    )
                ApiErrorKind.Timeout ->
                    return ApiFailure.Timeout(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code,
                        serverMessage = message,
                    )
                ApiErrorKind.Internal,
                ApiErrorKind.Database,
                ApiErrorKind.Io,
                ApiErrorKind.Private,
                ApiErrorKind.BrokenLink,
                ApiErrorKind.Unanticipated,
                ApiErrorKind.Other,
                ->
                    return ApiFailure.Server(
                        httpStatus = httpStatus,
                        kind = kind,
                        code = code ?: ApiErrorCode.DefInternal,
                        serverMessage = message,
                    )
                null -> Unit
            }

            when (code) {
                ApiErrorCode.InvalidCredentials ->
                    return ApiFailure.AuthFailed(
                        httpStatus = httpStatus,
                        kind = kind ?: ApiErrorKind.AuthFailed,
                        code = code,
                        serverMessage = message,
                    )
                ApiErrorCode.ResourceNotFound ->
                    return ApiFailure.NotFound(
                        httpStatus = httpStatus,
                        kind = kind ?: ApiErrorKind.NotExist,
                        code = code,
                        serverMessage = message,
                    )
                ApiErrorCode.InvalidReq, ApiErrorCode.EmptyReq, ApiErrorCode.ReqBodyRead ->
                    return ApiFailure.Validation(
                        httpStatus = httpStatus,
                        kind = kind ?: ApiErrorKind.InvalidRequest,
                        code = code,
                        serverMessage = message,
                    )
                else -> Unit
            }

            if (looksLikeCredentialFailure(error)) {
                return ApiFailure.AuthFailed(
                    httpStatus = httpStatus,
                    kind = kind ?: ApiErrorKind.AuthFailed,
                    code = code ?: ApiErrorCode.InvalidCredentials,
                    serverMessage = message,
                )
            }

            return when (httpStatus) {
                400 -> ApiFailure.Validation(
                    httpStatus = httpStatus,
                    kind = kind,
                    code = code,
                    serverMessage = message,
                )
                401 -> ApiFailure.Unauthorized(
                    httpStatus = httpStatus,
                    kind = kind ?: ApiErrorKind.Unauthorized,
                    code = code,
                    serverMessage = message,
                )
                403 -> ApiFailure.Forbidden(
                    httpStatus = httpStatus,
                    kind = kind ?: ApiErrorKind.Forbidden,
                    code = code,
                    serverMessage = message,
                )
                404 -> ApiFailure.NotFound(
                    httpStatus = httpStatus,
                    kind = kind ?: ApiErrorKind.NotExist,
                    code = code,
                    serverMessage = message,
                )
                422 -> ApiFailure.Conflict(
                    httpStatus = httpStatus,
                    kind = kind,
                    code = code,
                    serverMessage = message,
                )
                503 -> ApiFailure.Unavailable(
                    httpStatus = httpStatus,
                    kind = kind ?: ApiErrorKind.ServiceUnavailable,
                    code = code,
                    serverMessage = message,
                )
                504 -> ApiFailure.Timeout(
                    httpStatus = httpStatus,
                    kind = kind ?: ApiErrorKind.Timeout,
                    code = code,
                    serverMessage = message,
                )
                in 500..599 -> ApiFailure.Server(
                    httpStatus = httpStatus,
                    kind = kind ?: ApiErrorKind.Internal,
                    code = code ?: ApiErrorCode.DefInternal,
                    serverMessage = message,
                )
                else -> ApiFailure.Unknown(
                    httpStatus = httpStatus,
                    kind = kind,
                    code = code,
                    serverMessage = message,
                )
            }
        }

        private fun looksLikeCredentialFailure(error: ApiErrorBody?): Boolean {
            if (error == null) return false
            val haystack = listOfNotNull(
                error.type,
                error.code,
                error.message,
                error.description?.message,
                error.description?.title,
            ).joinToString(" ").lowercase()
            return "credential" in haystack ||
                "auth_failed" in haystack ||
                "password" in haystack ||
                "login" in haystack && "invalid" in haystack
        }
    }
}

@Serializable
private data class ApiErrorEnvelope(
    val error: ApiErrorBody? = null,
)
