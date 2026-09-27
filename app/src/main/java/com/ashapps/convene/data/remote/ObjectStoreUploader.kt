package com.ashapps.convene.data.remote

import com.ashapps.convene.api.ApiException
import com.ashapps.convene.api.ApiFailure
import com.ashapps.convene.di.PresignedOkHttp
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Max object size accepted by bill/poster confirm on the API. */
const val DIRECT_UPLOAD_MAX_BYTES: Long = 25L * 1024L * 1024L

/**
 * PUT file bytes to a presigned object-store URL.
 * Uses the Coil/presigned OkHttp client (loopback Host rewrite for local RustFS).
 * Does **not** send the Convene session cookie.
 */
@Singleton
class ObjectStoreUploader @Inject constructor(
    @PresignedOkHttp private val client: OkHttpClient,
) {
    suspend fun put(
        url: String,
        headers: Map<String, List<String>>,
        bytes: ByteArray,
        fallbackContentType: String?,
    ) = withContext(Dispatchers.IO) {
        require(url.isNotBlank()) { "Upload URL is missing." }
        val body = bytes.toRequestBody(null)
        val builder = Request.Builder().url(url).put(body)
        var hasContentType = false
        for ((name, values) in headers) {
            for (value in values) {
                builder.header(name, value)
                if (name.equals("Content-Type", ignoreCase = true)) {
                    hasContentType = true
                }
            }
        }
        if (!hasContentType) {
            builder.header(
                "Content-Type",
                fallbackContentType?.takeIf { it.isNotBlank() } ?: "application/octet-stream",
            )
        }
        try {
            client.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    throw ApiException(
                        ApiFailure.Unknown(
                            httpStatus = response.code,
                            serverMessage = "Object upload failed (${response.code}).",
                        ),
                    )
                }
            }
        } catch (error: ApiException) {
            throw error
        } catch (error: IOException) {
            throw ApiException(ApiFailure.Network(serverMessage = error.message))
        }
    }
}

fun requireDirectUploadSize(bytes: ByteArray) {
    require(bytes.isNotEmpty()) { "File is empty." }
    require(bytes.size.toLong() <= DIRECT_UPLOAD_MAX_BYTES) {
        "File is too large (max 25 MB)."
    }
}
