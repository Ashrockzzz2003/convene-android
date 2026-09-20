package com.ashapps.convene

import android.app.Application
import android.util.Log
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.serviceLoaderEnabled
import com.ashapps.convene.di.PresignedOkHttp
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import okhttp3.OkHttpClient

@HiltAndroidApp
class ConveneApp : Application(), SingletonImageLoader.Factory {

    @Inject
    @PresignedOkHttp
    lateinit var presignedOkHttp: OkHttpClient

    override fun onCreate() {
        super.onCreate()
        Log.i(
            "ConveneApi",
            "API_BASE_URL=${BuildConfig.API_BASE_URL} rewriteLoopback=${BuildConfig.REWRITE_PRESIGNED_LOOPBACK}",
        )
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            // Avoid the default OkHttp ServiceLoader client (no Host interceptor).
            .serviceLoaderEnabled(false)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { presignedOkHttp }))
            }
            .build()
}
