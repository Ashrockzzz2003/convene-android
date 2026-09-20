package com.ashapps.convene.di

import com.ashapps.convene.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ApiFlagsModule {
    @Provides
    @Singleton
    @UseMockApi
    fun provideUseMockApi(): Boolean = BuildConfig.USE_MOCK_API
}
