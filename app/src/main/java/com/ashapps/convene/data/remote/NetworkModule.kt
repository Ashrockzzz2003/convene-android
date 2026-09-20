package com.ashapps.convene.data.remote

import com.ashapps.convene.BuildConfig
import com.ashapps.convene.di.ApiBaseUrl
import com.ashapps.convene.di.PresignedOkHttp
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    @ApiBaseUrl
    fun provideApiBaseUrl(): String = BuildConfig.API_BASE_URL

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideCookieJar(
        persist: PrefsCookiePersist,
        @ApiBaseUrl baseUrl: String,
    ): SessionCookieJar {
        // Local cleartext API needs Secure cookies accepted over HTTP.
        // Hosted Cloud Run uses HTTPS + Secure; SameSite=None — normal jar rules.
        val allowSecureOverHttp = !baseUrl.startsWith("https://", ignoreCase = true)
        return SessionCookieJar(allowSecureOverHttp = allowSecureOverHttp, persist = persist)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(cookieJar: SessionCookieJar): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val contentType = original.body?.contentType()?.toString().orEmpty()
                val isMultipart = contentType.startsWith("multipart/", ignoreCase = true)
                val builder = original.newBuilder()
                    .header("Accept", "application/json")
                if (!isMultipart) {
                    builder.header("Content-Type", "application/json")
                }
                chain.proceed(builder.build())
            }
            .addInterceptor(logging)
            .build()
    }

    /** OkHttp for Coil / FileProvider downloads of RustFS presigned URLs. */
    @Provides
    @Singleton
    @PresignedOkHttp
    fun providePresignedOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(PresignedHostInterceptor)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        client: OkHttpClient,
        json: Json,
        @ApiBaseUrl baseUrl: String,
    ): Retrofit {
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideVenueApi(retrofit: Retrofit): VenueApi = retrofit.create(VenueApi::class.java)

    @Provides
    @Singleton
    fun provideStaffAllotmentApi(retrofit: Retrofit): StaffAllotmentApi =
        retrofit.create(StaffAllotmentApi::class.java)

    @Provides
    @Singleton
    fun provideStatusUpdateApi(retrofit: Retrofit): StatusUpdateApi =
        retrofit.create(StatusUpdateApi::class.java)

    @Provides
    @Singleton
    fun provideTransportApi(retrofit: Retrofit): TransportApi =
        retrofit.create(TransportApi::class.java)

    @Provides
    @Singleton
    fun provideAccommodationApi(retrofit: Retrofit): AccommodationApi =
        retrofit.create(AccommodationApi::class.java)

    @Provides
    @Singleton
    fun provideEventApi(retrofit: Retrofit): EventApi =
        retrofit.create(EventApi::class.java)

    @Provides
    @Singleton
    fun provideStaffApi(retrofit: Retrofit): StaffApi =
        retrofit.create(StaffApi::class.java)

    @Provides
    @Singleton
    fun providePosterApi(retrofit: Retrofit): PosterApi =
        retrofit.create(PosterApi::class.java)

    @Provides
    @Singleton
    fun provideProcurementApi(retrofit: Retrofit): ProcurementApi =
        retrofit.create(ProcurementApi::class.java)
}
