package com.ashapps.convene.di

import com.ashapps.convene.data.service.AuthService
import com.ashapps.convene.data.service.AccommodationService
import com.ashapps.convene.data.service.EventService
import com.ashapps.convene.data.service.FinanceService
import com.ashapps.convene.data.service.MockAuthService
import com.ashapps.convene.data.service.MockAccommodationService
import com.ashapps.convene.data.service.MockEventService
import com.ashapps.convene.data.service.MockFinanceService
import com.ashapps.convene.data.service.MockNotifyService
import com.ashapps.convene.data.service.MockPosterService
import com.ashapps.convene.data.service.MockStaffService
import com.ashapps.convene.data.service.MockStatusUpdateService
import com.ashapps.convene.data.service.MockTransportService
import com.ashapps.convene.data.service.MockVenueService
import com.ashapps.convene.data.service.NotifyService
import com.ashapps.convene.data.service.PosterService
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.data.service.StatusUpdateService
import com.ashapps.convene.data.service.TransportService
import com.ashapps.convene.data.service.VenueService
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

    @Binds @Singleton abstract fun bindStaffService(impl: MockStaffService): StaffService
    @Binds @Singleton abstract fun bindStatusService(impl: MockStatusUpdateService): StatusUpdateService
    @Binds @Singleton abstract fun bindNotifyService(impl: MockNotifyService): NotifyService
    @Binds @Singleton abstract fun bindVenueService(impl: MockVenueService): VenueService
    @Binds @Singleton abstract fun bindEventService(impl: MockEventService): EventService
    @Binds @Singleton abstract fun bindTransportService(impl: MockTransportService): TransportService
    @Binds @Singleton abstract fun bindAccommodationService(impl: MockAccommodationService): AccommodationService
    @Binds @Singleton abstract fun bindFinanceService(impl: MockFinanceService): FinanceService
    @Binds @Singleton abstract fun bindPosterService(impl: MockPosterService): PosterService
}
