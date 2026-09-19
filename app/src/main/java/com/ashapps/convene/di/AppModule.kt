package com.ashapps.convene.di

import com.ashapps.convene.data.service.AuthService
import com.ashapps.convene.data.service.MockAuthService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun bindAuthService(impl: MockAuthService): AuthService
}
