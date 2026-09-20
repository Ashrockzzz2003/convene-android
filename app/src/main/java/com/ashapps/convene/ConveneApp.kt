package com.ashapps.convene

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.ashapps.convene.di.PresignedOkHttp
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import okhttp3.OkHttpClient

@HiltAndroidApp
class ConveneApp : Application(), SingletonImageLoader.Factory {

    @Inject
    @PresignedOkHttp
    lateinit var presignedOkHttp: OkHttpClient

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                // Prefer our client (Host-preserving interceptor) over the default ServiceLoader OkHttp.
                add(OkHttpNetworkFetcherFactory(callFactory = { presignedOkHttp }))
            }
            .build()
}
