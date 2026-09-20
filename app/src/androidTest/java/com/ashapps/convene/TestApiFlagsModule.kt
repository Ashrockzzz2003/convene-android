package com.ashapps.convene

import com.ashapps.convene.di.ApiFlagsModule
import com.ashapps.convene.di.UseMockApi
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Force mock services for instrumented journeys (no live backend required). */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [ApiFlagsModule::class],
)
object TestApiFlagsModule {
    @Provides
    @Singleton
    @UseMockApi
    fun provideUseMockApi(): Boolean = true
}
