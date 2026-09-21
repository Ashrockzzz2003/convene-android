package com.ashapps.convene.api

import com.ashapps.convene.data.remote.ApiErrorBody
import com.ashapps.convene.data.remote.ApiErrorDescription
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiHandlerTest {

    private val handler = ApiHandler(Json { ignoreUnknownKeys = true })

    @Test
    fun mapsAuthFailedKind() {
        val failure = ApiHandler.mapFailure(
            401,
            ApiErrorBody(
                type = "ERR_KIND_AUTH_FAILED",
                code = "ERR_CODE_INVALID_CREDENTIALS",
                description = ApiErrorDescription(message = "Bad password"),
            ),
        )
        assertTrue(failure is ApiFailure.AuthFailed)
        assertEquals("Bad password", failure.userMessage)
        assertTrue(failure.isCredentialFailure)
    }

    @Test
    fun mapsShortInvalidCredentialsCode() {
        val failure = ApiHandler.mapFailure(
            401,
            ApiErrorBody(code = "invalid_credentials"),
        )
        assertTrue(failure is ApiFailure.AuthFailed)
        assertTrue(failure.isCredentialFailure)
    }

    @Test
    fun mapsNestedDescriptionOverFlatMessage() {
        val failure = ApiHandler.mapFailure(
            400,
            ApiErrorBody(
                type = "ERR_KIND_INVALID_REQUEST",
                code = "ERR_CODE_INVALID_REQ",
                message = "flat",
                description = ApiErrorDescription(message = "Name is required"),
            ),
        )
        assertTrue(failure is ApiFailure.Validation)
        assertEquals("Name is required", failure.userMessage)
    }

    @Test
    fun mapsForbiddenByKind() {
        val failure = ApiHandler.mapFailure(
            403,
            ApiErrorBody(type = "ERR_KIND_FORBIDDEN", code = "ERR_CODE_DEF_INTERNAL"),
        )
        assertTrue(failure is ApiFailure.Forbidden)
        assertEquals(ApiErrorKind.Forbidden, failure.kind)
        assertEquals(ApiErrorCode.DefInternal, failure.code)
    }

    @Test
    fun mapsNotFoundByHttpWhenBodyEmpty() {
        val failure = ApiHandler.mapFailure(404, null)
        assertTrue(failure is ApiFailure.NotFound)
    }

    @Test
    fun mapsUnauthorizedSessionVsCredentials() {
        val session = ApiHandler.mapFailure(
            401,
            ApiErrorBody(type = "ERR_KIND_UNAUTHORIZED", code = "ERR_CODE_DEF_INTERNAL"),
        )
        assertTrue(session is ApiFailure.Unauthorized)
        assertTrue(session.isSessionExpired)

        val creds = ApiHandler.mapFailure(
            401,
            ApiErrorBody(type = "ERR_KIND_AUTH_FAILED"),
        )
        assertTrue(creds.isCredentialFailure)
    }

    @Test
    fun mapsServerInternal() {
        val failure = ApiHandler.mapFailure(
            500,
            ApiErrorBody(type = "ERR_KIND_INTERNAL", code = "ERR_CODE_DEF_INTERNAL"),
        )
        assertTrue(failure is ApiFailure.Server)
    }

    @Test
    fun mapsConflictExist() {
        val failure = ApiHandler.mapFailure(
            422,
            ApiErrorBody(type = "ERR_KIND_EXIST"),
        )
        assertTrue(failure is ApiFailure.Conflict)
    }

    @Test
    fun runCatching_rethrowsCancellation() {
        assertThrows(CancellationException::class.java) {
            runBlocking {
                handler.runCatching<Unit> {
                    throw CancellationException("Job was cancelled")
                }
            }
        }
    }

    @Test
    fun wrap_rethrowsCancellation() {
        assertThrows(CancellationException::class.java) {
            handler.wrap(CancellationException("Job was cancelled"))
        }
    }
}
