package com.ashapps.convene.di

import com.ashapps.convene.data.service.AccommodationService
import com.ashapps.convene.data.service.AuthService
import com.ashapps.convene.data.service.EventService
import com.ashapps.convene.data.service.FinanceService
import com.ashapps.convene.data.service.HttpAccommodationService
import com.ashapps.convene.data.service.HttpAuthService
import com.ashapps.convene.data.service.HttpEventService
import com.ashapps.convene.data.service.HttpFinanceService
import com.ashapps.convene.data.service.HttpPosterService
import com.ashapps.convene.data.service.HttpStaffAllotmentService
import com.ashapps.convene.data.service.HttpStaffService
import com.ashapps.convene.data.service.HttpStatusUpdateService
import com.ashapps.convene.data.service.HttpTransportService
import com.ashapps.convene.data.service.HttpUsersService
import com.ashapps.convene.data.service.HttpVenueService
import com.ashapps.convene.data.service.MockAuthService
import com.ashapps.convene.data.service.MockAccommodationService
import com.ashapps.convene.data.service.MockEventService
import com.ashapps.convene.data.service.MockFinanceService
import com.ashapps.convene.data.service.MockNotifyService
import com.ashapps.convene.data.service.MockPosterService
import com.ashapps.convene.data.service.MockStaffAllotmentService
import com.ashapps.convene.data.service.MockStaffService
import com.ashapps.convene.data.service.MockStatusUpdateService
import com.ashapps.convene.data.service.MockTransportService
import com.ashapps.convene.data.service.MockUsersService
import com.ashapps.convene.data.service.MockVenueService
import com.ashapps.convene.data.service.NotifyService
import com.ashapps.convene.data.service.PosterService
import com.ashapps.convene.data.service.StaffAllotmentService
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.data.service.StatusUpdateService
import com.ashapps.convene.data.service.TransportService
import com.ashapps.convene.data.service.UsersService
import com.ashapps.convene.data.service.VenueService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAuthService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockAuthService>,
        http: Provider<HttpAuthService>,
    ): AuthService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun provideVenueService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockVenueService>,
        http: Provider<HttpVenueService>,
    ): VenueService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun provideStaffAllotmentService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockStaffAllotmentService>,
        http: Provider<HttpStaffAllotmentService>,
    ): StaffAllotmentService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun provideStaffService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockStaffService>,
        http: Provider<HttpStaffService>,
    ): StaffService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun provideStatusService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockStatusUpdateService>,
        http: Provider<HttpStatusUpdateService>,
    ): StatusUpdateService = if (useMock) mock.get() else http.get()

    @Provides @Singleton
    fun provideNotifyService(impl: MockNotifyService): NotifyService = impl

    @Provides
    @Singleton
    fun provideEventService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockEventService>,
        http: Provider<HttpEventService>,
    ): EventService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun provideTransportService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockTransportService>,
        http: Provider<HttpTransportService>,
    ): TransportService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun provideAccommodationService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockAccommodationService>,
        http: Provider<HttpAccommodationService>,
    ): AccommodationService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun provideFinanceService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockFinanceService>,
        http: Provider<HttpFinanceService>,
    ): FinanceService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun providePosterService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockPosterService>,
        http: Provider<HttpPosterService>,
    ): PosterService = if (useMock) mock.get() else http.get()

    @Provides
    @Singleton
    fun provideUsersService(
        @UseMockApi useMock: Boolean,
        mock: Provider<MockUsersService>,
        http: Provider<HttpUsersService>,
    ): UsersService = if (useMock) mock.get() else http.get()
}
