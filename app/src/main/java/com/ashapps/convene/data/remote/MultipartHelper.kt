package com.ashapps.convene.data.remote

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Build multipart parts for poster attachments / procurement bills.
 * Callers must ensure the OkHttp interceptor does not force JSON Content-Type
 * (see [NetworkModule] skip when `Content-Type` is already multipart).
 */
object MultipartHelper {
    fun filePart(
        bytes: ByteArray,
        fileName: String,
        mimeType: String?,
        formName: String = "file",
    ): MultipartBody.Part {
        val media = (mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream")
            .toMediaTypeOrNull()
        val body = bytes.toRequestBody(media)
        return MultipartBody.Part.createFormData(formName, fileName, body)
    }

    fun textPart(value: String): RequestBody =
        value.toRequestBody("text/plain".toMediaTypeOrNull())
}
