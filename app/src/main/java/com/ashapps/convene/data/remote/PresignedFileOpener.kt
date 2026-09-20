package com.ashapps.convene.data.remote

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.ashapps.convene.di.PresignedOkHttp
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Downloads a presigned URL (SigV4-safe via [PresignedHostInterceptor]) to cache
 * and opens it with [Intent.ACTION_VIEW] through [FileProvider].
 */
fun openPresignedInOtherApp(context: Context, url: String, mimeType: String, displayName: String? = null): Boolean {
    val client = EntryPointAccessors.fromApplication(
        context.applicationContext,
        PresignedOkHttpEntryPoint::class.java,
    ).presignedOkHttp()
    return runCatching {
        val file = downloadPresignedToCache(context, client, url, displayName)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open with"))
        true
    }.getOrDefault(false)
}

fun downloadPresignedToCache(
    context: Context,
    client: OkHttpClient,
    url: String,
    displayName: String? = null,
): File {
    val safeName = (displayName ?: "download")
        .replace(Regex("[^A-Za-z0-9._-]"), "_")
        .ifBlank { "download" }
    val dir = File(context.cacheDir, "presigned").apply { mkdirs() }
    val out = File(dir, "${System.currentTimeMillis()}_$safeName")
    val response = client.newCall(Request.Builder().url(url).get().build()).execute()
    if (!response.isSuccessful) {
        response.close()
        throw IOException("Presigned download failed: HTTP ${response.code}")
    }
    response.use { resp ->
        val body = resp.body ?: throw IOException("Empty body")
        out.outputStream().use { sink ->
            body.byteStream().use { source -> source.copyTo(sink) }
        }
    }
    return out
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PresignedOkHttpEntryPoint {
    @PresignedOkHttp
    fun presignedOkHttp(): OkHttpClient
}
