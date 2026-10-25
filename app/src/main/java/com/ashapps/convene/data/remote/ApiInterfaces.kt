package com.ashapps.convene.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiEnvelope<LoginData>>

    @GET("auth/me")
    suspend fun me(): Response<ApiEnvelope<MeData>>
}

interface VenueApi {
    @GET("venue")
    suspend fun listVenues(
        @Query("org_id") orgId: String? = null,
        @Query("include_hidden") includeHidden: Boolean? = null,
    ): Response<ApiEnvelope<VenueListData>>

    @GET("venue/{id}")
    suspend fun getVenue(@Path("id") id: String): Response<ApiEnvelope<ApiVenueDto>>

    @POST("venue")
    suspend fun createVenue(@Body body: CreateVenueRequest): Response<ApiEnvelope<ApiVenueDto>>

    @PATCH("venue/{id}")
    suspend fun updateVenue(
        @Path("id") id: String,
        @Body body: PatchVenueRequest,
    ): Response<ApiEnvelope<ApiVenueDto>>

    @DELETE("venue/{id}")
    suspend fun hideVenue(@Path("id") id: String): Response<ApiEnvelope<ApiVenueDto>>
}

interface StaffAllotmentApi {
    @GET("staffallotment")
    suspend fun list(
        @Query("org_id") orgId: String? = null,
        @Query("target_type") targetType: String? = null,
        @Query("target_id") targetId: String? = null,
        @Query("venue_id") venueId: String? = null,
        @Query("mine") mine: Boolean? = null,
    ): Response<ApiEnvelope<StaffAllotmentListData>>

    @GET("staffallotment/{id}")
    suspend fun get(@Path("id") id: String): Response<ApiEnvelope<ApiStaffAllotmentDto>>

    @POST("staffallotment")
    suspend fun create(
        @Body body: CreateStaffAllotmentRequest,
    ): Response<ApiEnvelope<ApiStaffAllotmentDto>>

    @PATCH("staffallotment/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body body: PatchStaffAllotmentRequest,
    ): Response<ApiEnvelope<ApiStaffAllotmentDto>>

    @retrofit2.http.DELETE("staffallotment/{id}")
    suspend fun delete(@Path("id") id: String): Response<ApiEnvelope<DeleteResultData>>
}

interface StatusUpdateApi {
    @GET("statusupdate")
    suspend fun list(
        @Query("org_id") orgId: String? = null,
        @Query("target_type") targetType: String? = null,
        @Query("target_id") targetId: String? = null,
    ): Response<ApiEnvelope<StatusUpdateListData>>

    @GET("statusupdate/{id}")
    suspend fun get(@Path("id") id: String): Response<ApiEnvelope<ApiStatusUpdateDto>>

    @POST("statusupdate")
    suspend fun create(
        @Body body: CreateStatusUpdateRequest,
    ): Response<ApiEnvelope<ApiStatusUpdateDto>>

    @PATCH("statusupdate/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body body: PatchStatusUpdateRequest,
    ): Response<ApiEnvelope<ApiStatusUpdateDto>>

    @retrofit2.http.DELETE("statusupdate/{id}")
    suspend fun delete(@Path("id") id: String): Response<ApiEnvelope<DeleteResultData>>
}

interface TransportApi {
    @GET("transport")
    suspend fun list(
        @Query("status") status: String? = null,
    ): Response<ApiEnvelope<TransportListData>>

    @GET("transport/{id}")
    suspend fun get(@Path("id") id: String): Response<ApiEnvelope<ApiTransportDto>>

    @POST("transport/new")
    suspend fun createDesk(
        @Body body: CreateTransportRequest,
    ): Response<ApiEnvelope<ApiTransportDto>>

    @POST("transport/{id}/allot")
    suspend fun allot(
        @Path("id") id: String,
        @Body body: AllotTransportRequest,
    ): Response<ApiEnvelope<ApiTransportDto>>

    @PATCH("transport/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body body: PatchTransportRequest,
    ): Response<ApiEnvelope<ApiTransportDto>>

    @GET("transport/self")
    suspend fun getSelf(): Response<ApiEnvelope<TransportSelfData>>

    @POST("transport/self")
    suspend fun createSelf(
        @Body body: CreateTransportRequest,
    ): Response<ApiEnvelope<ApiTransportDto>>

    @PATCH("transport/self")
    suspend fun updateSelf(
        @Body body: PatchTransportRequest,
    ): Response<ApiEnvelope<ApiTransportDto>>

    @POST("transport/self/change-request")
    suspend fun createChangeRequest(
        @Body body: CreateChangeRequestBody,
    ): Response<ApiEnvelope<ApiTransportDto>>

    @DELETE("transport/self/change-request")
    suspend fun deleteChangeRequest(
        @Query("leg") leg: String,
    ): Response<ApiEnvelope<ApiTransportDto>>
}

interface AccommodationApi {
    @GET("accommodation/pool")
    suspend fun listPools(): Response<ApiEnvelope<AccommodationPoolListData>>

    @GET("accommodation/pool/{id}")
    suspend fun getPool(@Path("id") id: String): Response<ApiEnvelope<ApiAccommodationPoolDto>>

    @POST("accommodation/pool")
    suspend fun createPool(
        @Body body: CreateAccommodationPoolRequest,
    ): Response<ApiEnvelope<ApiAccommodationPoolDto>>

    @PATCH("accommodation/pool/{id}")
    suspend fun updatePool(
        @Path("id") id: String,
        @Body body: PatchAccommodationPoolRequest,
    ): Response<ApiEnvelope<ApiAccommodationPoolDto>>

    @DELETE("accommodation/pool/{id}")
    suspend fun deletePool(
        @Path("id") id: String,
    ): Response<ApiEnvelope<DeleteResultData>>

    @POST("accommodation/pool/{id}/rooms/{roomId}/move")
    suspend fun moveRoom(
        @Path("id") poolId: String,
        @Path("roomId") roomId: String,
        @Body body: MoveAccommodationRoomRequest,
    ): Response<ApiEnvelope<ApiAccommodationRoomDto>>

    @GET("accommodation/pool/{id}/rooms")
    suspend fun listRooms(
        @Path("id") poolId: String,
    ): Response<ApiEnvelope<AccommodationRoomListData>>

    @POST("accommodation/pool/{id}/rooms")
    suspend fun createRoom(
        @Path("id") poolId: String,
        @Body body: CreateAccommodationRoomRequest,
    ): Response<ApiEnvelope<ApiAccommodationRoomDto>>

    @GET("accommodation/pool/{id}/rooms/{roomId}")
    suspend fun getRoom(
        @Path("id") poolId: String,
        @Path("roomId") roomId: String,
    ): Response<ApiEnvelope<ApiAccommodationRoomDto>>

    @PATCH("accommodation/pool/{id}/rooms/{roomId}")
    suspend fun updateRoom(
        @Path("id") poolId: String,
        @Path("roomId") roomId: String,
        @Body body: PatchAccommodationRoomRequest,
    ): Response<ApiEnvelope<ApiAccommodationRoomDto>>

    @retrofit2.http.DELETE("accommodation/pool/{id}/rooms/{roomId}")
    suspend fun deleteRoom(
        @Path("id") poolId: String,
        @Path("roomId") roomId: String,
    ): Response<ApiEnvelope<DeleteResultData>>

    @POST("accommodation/pool/{id}/rooms/{roomId}/allot")
    suspend fun allotBed(
        @Path("id") poolId: String,
        @Path("roomId") roomId: String,
        @Body body: CreateBedAllotmentRequest,
    ): Response<ApiEnvelope<ApiBedAllotmentDto>>

    @retrofit2.http.DELETE("accommodation/pool/{id}/rooms/{roomId}/allot/{allotId}")
    suspend fun deleteAllotment(
        @Path("id") poolId: String,
        @Path("roomId") roomId: String,
        @Path("allotId") allotId: String,
    ): Response<ApiEnvelope<DeleteResultData>>

    @GET("accommodation/me")
    suspend fun me(): Response<ApiEnvelope<ApiSelfAccommodationDto>>

    @POST("accommodation/request")
    suspend fun requestStay(
        @Body body: CreateStayRequestBody,
    ): Response<ApiEnvelope<ApiSelfAccommodationDto>>
}

interface EventApi {
    @GET("event")
    suspend fun list(
        @Query("venue_id") venueId: String? = null,
    ): Response<ApiEnvelope<EventListData>>

    @GET("event/{id}")
    suspend fun get(@Path("id") id: String): Response<ApiEnvelope<ApiEventDto>>

    @POST("event")
    suspend fun create(
        @Body body: CreateEventRequest,
    ): Response<ApiEnvelope<ApiEventDto>>

    @PATCH("event/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body body: PatchEventRequest,
    ): Response<ApiEnvelope<ApiEventDto>>

    @retrofit2.http.DELETE("event/{id}")
    suspend fun delete(
        @Path("id") id: String,
    ): Response<ApiEnvelope<DeleteResultData>>

    @GET("event/{id}/speaker")
    suspend fun listSpeakers(
        @Path("id") eventId: String,
    ): Response<ApiEnvelope<EventSpeakerListData>>

    @POST("event/{id}/speaker")
    suspend fun createSpeaker(
        @Path("id") eventId: String,
        @Body body: CreateSpeakerRequest,
    ): Response<ApiEnvelope<ApiEventSpeakerDto>>

    @PATCH("event/{id}/speaker/{speakerId}")
    suspend fun updateSpeaker(
        @Path("id") eventId: String,
        @Path("speakerId") speakerId: String,
        @Body body: PatchSpeakerRequest,
    ): Response<ApiEnvelope<ApiEventSpeakerDto>>

    @retrofit2.http.DELETE("event/{id}/speaker/{speakerId}")
    suspend fun deleteSpeaker(
        @Path("id") eventId: String,
        @Path("speakerId") speakerId: String,
    ): Response<ApiEnvelope<DeleteResultData>>

    @GET("event/{id}/registration")
    suspend fun listRegistrations(
        @Path("id") eventId: String,
    ): Response<ApiEnvelope<EventRegistrationListData>>

    @POST("event/{id}/registration")
    suspend fun createRegistration(
        @Path("id") eventId: String,
        @Body body: CreateEventRegistrationRequest,
    ): Response<ApiEnvelope<ApiEventRegistrationDto>>

    @GET("event/{id}/entry")
    suspend fun listEntries(
        @Path("id") eventId: String,
    ): Response<ApiEnvelope<EventEntryListData>>

    @POST("event/{id}/entry")
    suspend fun createEntries(
        @Path("id") eventId: String,
        @Body body: CreateEventEntryRequest,
    ): Response<ApiEnvelope<EventEntryListData>>

    @PATCH("event/{id}/entry/{entryId}")
    suspend fun updateEntry(
        @Path("id") eventId: String,
        @Path("entryId") entryId: String,
        @Body body: PatchEventEntryRequest,
    ): Response<ApiEnvelope<ApiEventEntryDto>>

    @retrofit2.http.DELETE("event/{id}/entry/{entryId}")
    suspend fun deleteEntry(
        @Path("id") eventId: String,
        @Path("entryId") entryId: String,
    ): Response<ApiEnvelope<DeleteResultData>>
}

interface StaffApi {
    @GET("staff")
    suspend fun list(
        @Query("org_id") orgId: String? = null,
        @Query("q") q: String? = null,
    ): Response<ApiEnvelope<StaffUserListData>>

    @GET("staff/{id}")
    suspend fun get(@Path("id") id: String): Response<ApiEnvelope<ApiStaffUserDto>>

    @POST("staff")
    suspend fun create(
        @Body body: CreateStaffUserRequest,
    ): Response<ApiEnvelope<ApiStaffUserDto>>

    @PATCH("staff/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body body: PatchStaffUserRequest,
    ): Response<ApiEnvelope<ApiStaffUserDto>>

    @retrofit2.http.DELETE("staff/{id}")
    suspend fun delete(@Path("id") id: String): Response<ApiEnvelope<DeleteResultData>>
}

interface PosterApi {
    @GET("poster")
    suspend fun list(
        @Query("venue_id") venueId: String? = null,
        @Query("event_id") eventId: String? = null,
        @Query("status") status: String? = null,
        @Query("poster_type") posterType: String? = null,
        @Query("q") q: String? = null,
    ): Response<ApiEnvelope<PosterListData>>

    @POST("poster")
    suspend fun create(@Body body: CreatePosterRequest): Response<ApiEnvelope<ApiPosterDto>>

    @GET("poster/{id}")
    suspend fun get(@Path("id") id: String): Response<ApiEnvelope<ApiPosterDto>>

    @PATCH("poster/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body body: PatchPosterRequest,
    ): Response<ApiEnvelope<ApiPosterDto>>

    @POST("poster/{id}/submit")
    suspend fun submit(@Path("id") id: String): Response<ApiEnvelope<ApiPosterDto>>

    @POST("poster/{id}/approve")
    suspend fun approve(@Path("id") id: String): Response<ApiEnvelope<ApiPosterDto>>

    @POST("poster/{id}/reject")
    suspend fun reject(
        @Path("id") id: String,
        @Body body: RejectPosterRequest,
    ): Response<ApiEnvelope<ApiPosterDto>>

    @POST("poster/{id}/cancel")
    suspend fun cancel(@Path("id") id: String): Response<ApiEnvelope<ApiPosterDto>>

    @GET("poster/{id}/comment")
    suspend fun listComments(@Path("id") id: String): Response<ApiEnvelope<PosterCommentListData>>

    @POST("poster/{id}/comment")
    suspend fun addComment(
        @Path("id") id: String,
        @Body body: PosterCommentRequest,
    ): Response<ApiEnvelope<ApiPosterCommentDto>>

    @GET("poster/{id}/timeline")
    suspend fun timeline(@Path("id") id: String): Response<ApiEnvelope<PosterTimelineListData>>

    @GET("poster/{id}/version")
    suspend fun listVersions(@Path("id") id: String): Response<ApiEnvelope<PosterVersionsData>>

    @GET("poster/{id}/version/{n}")
    suspend fun getVersion(
        @Path("id") id: String,
        @Path("n") version: Int,
    ): Response<ApiEnvelope<ApiPosterDto>>

    @POST("poster/{id}/attachment/presign")
    suspend fun presignAttachment(
        @Path("id") id: String,
        @Body body: PresignAttachmentRequest,
    ): Response<ApiEnvelope<PresignAttachmentResponse>>

    @POST("poster/{id}/attachment/confirm")
    suspend fun confirmAttachment(
        @Path("id") id: String,
        @Body body: ConfirmAttachmentRequest,
    ): Response<ApiEnvelope<ApiPosterDto>>

    @GET("poster/{id}/attachment/{attachmentId}")
    suspend fun refreshAttachment(
        @Path("id") id: String,
        @Path("attachmentId") attachmentId: String,
    ): Response<ApiEnvelope<ApiPosterAttachmentDownloadDto>>

    @POST("poster/{id}/reviewer")
    suspend fun addReviewers(
        @Path("id") id: String,
        @Body body: AddPosterReviewersRequest,
    ): Response<ApiEnvelope<ApiPosterDto>>

    @retrofit2.http.DELETE("poster/{id}/reviewer/{userId}")
    suspend fun removeReviewer(
        @Path("id") id: String,
        @Path("userId") userId: String,
    ): Response<ApiEnvelope<ApiPosterDto>>
}

interface ProcurementApi {
    @GET("procurement")
    suspend fun list(): Response<ApiEnvelope<List<ApiProcurementDto>>>

    @GET("procurement/summary")
    suspend fun summary(): Response<ApiEnvelope<ApiProcurementSummaryDto>>

    @POST("procurement")
    suspend fun create(@Body body: CreateProcurementRequest): Response<ApiEnvelope<ApiProcurementDto>>

    @GET("procurement/{id}")
    suspend fun get(@Path("id") id: String): Response<ApiEnvelope<ApiProcurementDto>>

    @PATCH("procurement/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body body: PatchProcurementRequest,
    ): Response<ApiEnvelope<ApiProcurementDto>>

    @POST("procurement/{id}/submit")
    suspend fun submit(
        @Path("id") id: String,
        @Body body: SubmitProcurementRequest,
    ): Response<ApiEnvelope<ApiProcurementDto>>

    @POST("procurement/{id}/approve")
    suspend fun approve(@Path("id") id: String): Response<ApiEnvelope<ApiProcurementDto>>

    @POST("procurement/{id}/reject")
    suspend fun reject(
        @Path("id") id: String,
        @Body body: RejectPosterRequest,
    ): Response<ApiEnvelope<ApiProcurementDto>>

    @POST("procurement/{id}/cancel")
    suspend fun cancel(@Path("id") id: String): Response<ApiEnvelope<ApiProcurementDto>>

    @POST("procurement/{id}/dispatch")
    suspend fun dispatch(
        @Path("id") id: String,
        @Body body: DispatchAmountRequest,
    ): Response<ApiEnvelope<ApiProcurementDto>>

    @POST("procurement/{id}/undispatch")
    suspend fun undispatch(
        @Path("id") id: String,
        @Body body: DispatchAmountRequest,
    ): Response<ApiEnvelope<ApiProcurementDto>>

    @GET("procurement/{id}/comment")
    suspend fun listComments(@Path("id") id: String): Response<ApiEnvelope<List<ApiProcurementCommentDto>>>

    @POST("procurement/{id}/comment")
    suspend fun addComment(
        @Path("id") id: String,
        @Body body: PosterCommentRequest,
    ): Response<ApiEnvelope<ApiProcurementCommentDto>>

    @retrofit2.http.DELETE("procurement/{id}/comment/{commentId}")
    suspend fun deleteComment(
        @Path("id") id: String,
        @Path("commentId") commentId: String,
    ): Response<ApiEnvelope<DeleteResultData>>

    @GET("procurement/{id}/timeline")
    suspend fun timeline(@Path("id") id: String): Response<ApiEnvelope<List<ApiProcurementTimelineDto>>>

    @GET("procurement/{id}/bills")
    suspend fun listBills(@Path("id") id: String): Response<ApiEnvelope<List<ApiProcurementBillDto>>>

    @POST("procurement/{id}/bills/presign")
    suspend fun presignBill(
        @Path("id") id: String,
        @Body body: PresignBillRequest,
    ): Response<ApiEnvelope<PresignBillResponse>>

    @POST("procurement/{id}/bills/confirm")
    suspend fun confirmBill(
        @Path("id") id: String,
        @Body body: ConfirmBillRequest,
    ): Response<ApiEnvelope<ApiProcurementBillDto>>

    @GET("procurement/bill/{billId}")
    suspend fun getBill(@Path("billId") billId: String): Response<ApiEnvelope<ApiProcurementBillDto>>

    @GET("procurement/bill/{lineageId}/versions")
    suspend fun listBillVersions(
        @Path("lineageId") lineageId: String,
    ): Response<ApiEnvelope<List<ApiProcurementBillDto>>>

    @POST("procurement/bill/{lineageId}/file/presign")
    suspend fun presignBillFile(
        @Path("lineageId") lineageId: String,
        @Body body: PresignBillRequest,
    ): Response<ApiEnvelope<PresignBillResponse>>

    @POST("procurement/bill/{lineageId}/file/confirm")
    suspend fun confirmBillFile(
        @Path("lineageId") lineageId: String,
        @Body body: ConfirmBillRequest,
    ): Response<ApiEnvelope<ApiProcurementBillDto>>

    @POST("procurement/bill/{billId}/submit")
    suspend fun submitBill(
        @Path("billId") billId: String,
        @Body body: SubmitProcurementRequest,
    ): Response<ApiEnvelope<ApiProcurementBillDto>>

    @POST("procurement/bill/{billId}/approve")
    suspend fun approveBill(@Path("billId") billId: String): Response<ApiEnvelope<ApiProcurementBillDto>>

    @POST("procurement/bill/{billId}/reject")
    suspend fun rejectBill(
        @Path("billId") billId: String,
        @Body body: RejectPosterRequest,
    ): Response<ApiEnvelope<ApiProcurementBillDto>>

    @retrofit2.http.DELETE("procurement/bill/{billId}")
    suspend fun deleteBill(@Path("billId") billId: String): Response<ApiEnvelope<DeleteResultData>>
}

interface UsersApi {
    @GET("users/registrations")
    suspend fun listRegistrations(
        @Query("q") q: String? = null,
        @Query("status") status: String? = null,
    ): Response<ApiEnvelope<RegistrationListData>>

    @POST("users/sync")
    suspend fun sync(): Response<ApiEnvelope<ApiSyncReportDto>>

    @GET("users/revenue")
    suspend fun revenue(): Response<ApiEnvelope<ApiRevenueDto>>
}

