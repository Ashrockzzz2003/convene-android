package com.ashapps.convene.data.remote

import com.ashapps.convene.api.ApiException
import com.ashapps.convene.api.ApiFailure
import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.AuthLoginResult
import com.ashapps.convene.data.service.HttpAccommodationService
import com.ashapps.convene.data.service.HttpAuthService
import com.ashapps.convene.data.service.HttpEventService
import com.ashapps.convene.data.service.HttpStaffAllotmentService
import com.ashapps.convene.data.service.HttpStatusUpdateService
import com.ashapps.convene.data.service.HttpTransportService
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.data.service.HttpVenueService
import com.ashapps.convene.data.service.MockAuthService
import org.junit.Assert.assertNull
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class HttpApiJourneyTest {

    private lateinit var server: MockWebServer
    private lateinit var cookieJar: SessionCookieJar
    private lateinit var authApi: AuthApi
    private lateinit var venueApi: VenueApi
    private lateinit var statusApi: StatusUpdateApi
    private lateinit var transportApi: TransportApi
    private lateinit var accommodationApi: AccommodationApi
    private lateinit var eventApi: EventApi
    private lateinit var retrofit: Retrofit
    private lateinit var api: ApiHandler
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        cookieJar = SessionCookieJar(allowSecureOverHttp = true)
        api = ApiHandler(json)
        val client = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor { chain ->
                val request = chain.request()
                val hasMultipart = request.body?.contentType()?.type == "multipart"
                val next = if (hasMultipart || request.header("Content-Type") != null) {
                    request
                } else {
                    request.newBuilder().header("Content-Type", "application/json").build()
                }
                chain.proceed(next)
            }
            .build()
        retrofit = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        authApi = retrofit.create(AuthApi::class.java)
        venueApi = retrofit.create(VenueApi::class.java)
        statusApi = retrofit.create(StatusUpdateApi::class.java)
        transportApi = retrofit.create(TransportApi::class.java)
        accommodationApi = retrofit.create(AccommodationApi::class.java)
        eventApi = retrofit.create(EventApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun login_success_setsCookieAndReturnsUser() = runTest {
        val foodOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Food)
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "convene_session=abc; Path=/; HttpOnly; Secure")
                .setBody(
                    """
                    {"data":{"user":{"id":"u1","email":"admin@gmail.com",
                    "is_platform_administrator":true,"is_general_admin":false,
                    "memberships":[{"org_id":"$foodOrg","org_slug":"food","role":"admin"}]},
                    "session":{"id":"s1"}},"error":null}
                    """.trimIndent(),
                ),
        )
        val auth = HttpAuthService(authApi, cookieJar, api)
        val result = auth.login("admin@gmail.com", "admin123")
        assertTrue(result is AuthLoginResult.Authenticated)
        val user = (result as AuthLoginResult.Authenticated).user
        assertTrue(user.isPlatformAdministrator)
        assertTrue(cookieJar.hasSessionCookie())
        assertEquals("admin@gmail.com", user.email)
    }

    @Test
    fun login_badCredentials_throws() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody(
                    """{"data":null,"error":{"type":"ERR_KIND_AUTH_FAILED",
                    "code":"ERR_CODE_INVALID_CREDENTIALS",
                    "description":{"message":"The email or password you entered is incorrect."}}}""",
                ),
        )
        val auth = HttpAuthService(authApi, cookieJar, api)
        try {
            auth.login("x@y.com", "bad")
            error("expected ApiException")
        } catch (e: ApiException) {
            assertTrue(e.failure is ApiFailure.AuthFailed)
            assertTrue(e.failure.isCredentialFailure)
        }
    }

    @Test
    fun me_restoresUserWhenCookiePresent() = runTest {
        cookieJar.saveFromResponse(
            server.url("/"),
            listOf(
                okhttp3.Cookie.Builder()
                    .name("convene_session")
                    .value("tok")
                    .domain(server.hostName)
                    .path("/")
                    .build(),
            ),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"user":{"id":"u1","email":"admin@gmail.com",
                "is_platform_administrator":true,"is_general_admin":false,"memberships":[]}},"error":null}""",
            ),
        )
        val auth = HttpAuthService(authApi, cookieJar, api)
        val user = auth.me()
        assertEquals("admin@gmail.com", user?.email)
    }

    @Test
    fun venueList_usesOrgIdQuery_forMember() = runTest {
        val foodOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Food)
        val session = ConveneSession(
            authService = Provider { MockAuthService() },
            cookieJar = cookieJar,
        )
        session.handleSignedIn(
            com.ashapps.convene.data.model.User(
                email = "food@x.com",
                memberships = listOf(
                    com.ashapps.convene.data.model.OrgMembership(foodOrg, "food", "admin"),
                ),
            ),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"venues":[{"id":"0198c2d1-0000-7000-8000-000000000111",
                "org_id":"$foodOrg","name":"Food Court A","description":"Lunch",
                "is_hidden":false}]},"error":null}""",
            ),
        )
        val venues = HttpVenueService(venueApi, statusApi, eventApi, session, api).fetchVenues()
        assertEquals(1, venues.size)
        assertEquals("Food Court A", venues[0].name)
        val recorded = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(recorded.path!!.contains("org_id=$foodOrg"))
    }

    @Test
    fun venueDetail_mapsDto() = runTest {
        val foodOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Food)
        val id = "0198c2d1-0000-7000-8000-000000000111"
        val session = ConveneSession(
            authService = Provider { MockAuthService() },
            cookieJar = cookieJar,
        )
        session.handleSignedIn(
            com.ashapps.convene.data.model.User(email = "a@x.com", isPlatformAdministrator = true),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","org_id":"$foodOrg","name":"Food Court A",
                "description":"Lunch","is_hidden":false},"error":null}""",
            ),
        )
        val detail = HttpVenueService(venueApi, statusApi, eventApi, session, api).fetchVenueDetail(java.util.UUID.fromString(id))
        assertEquals("Food Court A", detail.venue.name)
        assertEquals(foodOrg, detail.venue.orgId)
    }

    @Test
    fun createVenue_postsBody_andMapsResponse() = runTest {
        val foodOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Food)
        val id = "0198c2d1-0000-7000-8000-000000000222"
        val session = ConveneSession(
            authService = Provider { MockAuthService() },
            cookieJar = cookieJar,
        )
        session.handleSignedIn(
            com.ashapps.convene.data.model.User(email = "admin@x.com", isPlatformAdministrator = true),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","org_id":"$foodOrg","name":"New Court",
                "description":"Snacks","is_hidden":false},"error":null}""",
            ),
        )
        val created = HttpVenueService(venueApi, statusApi, eventApi, session, api).createVenue(
            com.ashapps.convene.data.model.VenueDraft(
                name = "New Court",
                description = "Snacks",
                venueType = com.ashapps.convene.data.model.VenueType.FOOD,
            ),
        )
        assertEquals("New Court", created.name)
        assertEquals(foodOrg, created.orgId)
        val recorded = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", recorded.method)
        assertTrue(recorded.path!!.endsWith("/venue") || recorded.path!!.contains("/venue"))
        assertTrue(recorded.body.readUtf8().contains(foodOrg))
    }

    @Test
    fun updateVenue_patchesName() = runTest {
        val foodOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Food)
        val id = "0198c2d1-0000-7000-8000-000000000111"
        val session = ConveneSession(
            authService = Provider { MockAuthService() },
            cookieJar = cookieJar,
        )
        session.handleSignedIn(
            com.ashapps.convene.data.model.User(email = "admin@x.com", isGeneralAdmin = true),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","org_id":"$foodOrg","name":"Renamed Court",
                "description":"Updated","is_hidden":false},"error":null}""",
            ),
        )
        val updated = HttpVenueService(venueApi, statusApi, eventApi, session, api).updateVenue(
            java.util.UUID.fromString(id),
            com.ashapps.convene.data.model.VenueDraft(
                id = java.util.UUID.fromString(id),
                name = "Renamed Court",
                description = "Updated",
                venueType = com.ashapps.convene.data.model.VenueType.FOOD,
                orgId = foodOrg,
            ),
        )
        assertEquals("Renamed Court", updated.name)
        val recorded = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("PATCH", recorded.method)
        assertTrue(recorded.path!!.contains(id))
    }

    @Test
    fun createVenue_rejectsNonAdmin() = runTest {
        val session = ConveneSession(
            authService = Provider { MockAuthService() },
            cookieJar = cookieJar,
        )
        session.handleSignedIn(
            com.ashapps.convene.data.model.User(
                email = "member@x.com",
                memberships = listOf(
                    com.ashapps.convene.data.model.OrgMembership(
                        OrgCatalog.bySlug.getValue(AccessRulesOrg.Food),
                        "food",
                        "admin",
                    ),
                ),
            ),
        )
        try {
            HttpVenueService(venueApi, statusApi, eventApi, session, api).createVenue(
                com.ashapps.convene.data.model.VenueDraft(
                    name = "Nope",
                    venueType = com.ashapps.convene.data.model.VenueType.FOOD,
                ),
            )
            error("expected ApiException")
        } catch (e: ApiException) {
            assertTrue(e.failure is ApiFailure.Forbidden)
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun staffAllotment_listCreateDelete_forVenue() = runTest {
        val foodOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Food)
        val venueId = "0198c2d1-0000-7000-8000-000000000111"
        val userId = "0198c2d0-0000-7000-8000-000000000042"
        val allotmentId = "0198c2d1-0000-7000-8000-000000000333"
        val staffApi = retrofit.create(StaffAllotmentApi::class.java)
        val directoryApi = retrofit.create(StaffApi::class.java)
        val service = HttpStaffAllotmentService(staffApi, directoryApi, api)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"allotments":[{"id":"$allotmentId","org_id":"$foodOrg",
                "org_member_id":"om1","target_type":"venue","target_id":"$venueId",
                "venue_id":"$venueId","title":"Lead","description":"Shift notes",
                "status":"upcoming"}]},"error":null}""",
            ),
        )
        val listed = service.listForVenue(java.util.UUID.fromString(venueId))
        assertEquals(1, listed.size)
        assertEquals("Lead", listed[0].title)
        assertEquals("Shift notes", listed[0].description)
        val listReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(listReq.path!!.contains("target_type=venue"))
        assertTrue(listReq.path!!.contains("target_id=$venueId"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$allotmentId","org_id":"$foodOrg","org_member_id":"om1",
                "target_type":"venue","target_id":"$venueId","venue_id":"$venueId",
                "title":"Food court lead","description":"Morning shift","status":"ongoing"},"error":null}""",
            ),
        )
        val created = service.create(
            com.ashapps.convene.data.model.StaffAllotmentCreate(
                orgId = foodOrg,
                targetId = java.util.UUID.fromString(venueId),
                userId = userId,
                title = "Food court lead",
                description = "Morning shift",
                status = com.ashapps.convene.data.model.WorkStatus.ONGOING,
            ),
        )
        assertEquals("Food court lead", created.title)
        assertEquals("Morning shift", created.description)
        assertEquals(userId, created.userId)
        val createReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", createReq.method)
        val createBody = createReq.body.readUtf8()
        assertTrue(createBody.contains(userId))
        assertTrue(createBody.contains("Morning shift"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"0198c2d1-0000-7000-8000-000000000334","org_id":"$foodOrg",
                "org_member_id":"om1","target_type":"venue","target_id":"$venueId",
                "venue_id":"$venueId","title":"Second lead","status":"upcoming"},"error":null}""",
            ),
        )
        val second = service.create(
            com.ashapps.convene.data.model.StaffAllotmentCreate(
                orgId = foodOrg,
                targetId = java.util.UUID.fromString(venueId),
                userId = userId,
                title = "Second lead",
            ),
        )
        assertEquals("Second lead", second.title)
        assertEquals("POST", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(MockResponse().setBody("""{"data":{"deleted":true},"error":null}"""))
        service.delete(java.util.UUID.fromString(allotmentId))
        assertEquals("DELETE", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"users":[{"id":"$userId","name":"Meera","email":"meera@example.com",
                "phone":"+9199","state":"active","orgs":[{"org_id":"$foodOrg","org_slug":"food",
                "role":"member"}]}]},"error":null}""",
            ),
        )
        val assignees = service.assignableMembers(foodOrg)
        assertEquals(1, assignees.size)
        assertEquals("Meera", assignees[0].name)
        assertTrue(assignees[0].verticals.contains(com.ashapps.convene.data.model.Vertical.FOOD))
        val assignReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(assignReq.path!!.contains("/staff"))
        assertTrue(assignReq.path!!.contains("org_id=$foodOrg"))
    }

    @Test
    fun staffAllotment_forbidden_mapsApiFailure() = runTest {
        val staffApi = retrofit.create(StaffAllotmentApi::class.java)
        val directoryApi = retrofit.create(StaffApi::class.java)
        val service = HttpStaffAllotmentService(staffApi, directoryApi, api)
        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody(
                    """{"data":null,"error":{"type":"ERR_KIND_FORBIDDEN",
                    "code":"ERR_CODE_DEF_INTERNAL",
                    "description":{"message":"Forbidden"}}}""",
                ),
        )
        try {
            service.listForVenue(java.util.UUID.randomUUID())
            error("expected ApiException")
        } catch (e: ApiException) {
            assertTrue(e.failure is ApiFailure.Forbidden)
        }
    }

    @Test
    fun statusUpdate_listCreateDelete_forVenue() = runTest {
        val foodOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Food)
        val venueId = "0198c2d1-0000-7000-8000-000000000111"
        val updateId = "0198c2d1-0000-7000-8000-000000000444"
        val service = HttpStatusUpdateService(statusApi, venueApi, api)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"updates":[{"id":"$updateId","org_id":"$foodOrg",
                "target_type":"venue","target_id":"$venueId","message":"Doors open",
                "category":"INFO","severity":"LOW","source":"MANUAL"}]},"error":null}""",
            ),
        )
        val listed = service.list(
            com.ashapps.convene.data.model.StatusTarget(
                com.ashapps.convene.data.model.StatusTargetType.VENUE,
                java.util.UUID.fromString(venueId),
            ),
        )
        assertEquals(1, listed.size)
        assertEquals("Doors open", listed[0].message)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$updateId","org_id":"$foodOrg","target_type":"venue",
                "target_id":"$venueId","message":"Doors open at 9","category":"INFO",
                "severity":"LOW","source":"MANUAL"},"error":null}""",
            ),
        )
        service.create(
            com.ashapps.convene.data.model.StatusUpdateEntry(
                target = com.ashapps.convene.data.model.StatusTarget(
                    com.ashapps.convene.data.model.StatusTargetType.VENUE,
                    java.util.UUID.fromString(venueId),
                ),
                message = "Doors open at 9",
                orgId = foodOrg,
            ),
        )
        assertEquals("POST", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(MockResponse().setBody("""{"data":{"deleted":true},"error":null}"""))
        service.delete(
            java.util.UUID.fromString(updateId),
            com.ashapps.convene.data.model.StatusTarget(
                com.ashapps.convene.data.model.StatusTargetType.VENUE,
                java.util.UUID.fromString(venueId),
            ),
        )
        assertEquals("DELETE", server.takeRequest(2, TimeUnit.SECONDS)!!.method)
    }

    @Test
    fun statusUpdate_createForEventAndAccommodationPool() = runTest {
        val hallOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Hall)
        val accOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Accommodation)
        val eventId = "0198c2d1-0000-7000-8000-000000000211"
        val poolId = "0198c2d1-0000-7000-8000-000000000311"
        val service = HttpStatusUpdateService(statusApi, venueApi, api)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"0198c2d1-0000-7000-8000-000000000411","org_id":"$hallOrg",
                "target_type":"event","target_id":"$eventId","message":"Doors open",
                "category":"INFO","severity":"LOW","source":"MANUAL"},"error":null}""",
            ),
        )
        service.create(
            com.ashapps.convene.data.model.StatusUpdateEntry(
                target = com.ashapps.convene.data.model.StatusTarget(
                    com.ashapps.convene.data.model.StatusTargetType.EVENT,
                    java.util.UUID.fromString(eventId),
                ),
                message = "Doors open",
            ),
        )
        val eventBody = server.takeRequest(2, TimeUnit.SECONDS)!!.body.readUtf8()
        assertTrue(eventBody.contains("\"target_type\":\"event\""))
        assertTrue(eventBody.contains("\"org_id\":\"$hallOrg\""))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"0198c2d1-0000-7000-8000-000000000412","org_id":"$accOrg",
                "target_type":"accommodation_pool","target_id":"$poolId","message":"Desk open",
                "category":"ACCOMMODATION","severity":"LOW","source":"MANUAL"},"error":null}""",
            ),
        )
        service.create(
            com.ashapps.convene.data.model.StatusUpdateEntry(
                target = com.ashapps.convene.data.model.StatusTarget(
                    com.ashapps.convene.data.model.StatusTargetType.ACCOMMODATION_POOL,
                    java.util.UUID.fromString(poolId),
                ),
                message = "Desk open",
                category = com.ashapps.convene.data.model.StatusCategory.ACCOMMODATION,
            ),
        )
        val poolBody = server.takeRequest(2, TimeUnit.SECONDS)!!.body.readUtf8()
        assertTrue(poolBody.contains("\"target_type\":\"accommodation_pool\""))
        assertTrue(poolBody.contains("\"org_id\":\"$accOrg\""))
    }

    @Test
    fun transport_listCreateAllotComplete() = runTest {
        val transportOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Transport)
        val id = "0198c2d1-0000-7000-8000-000000000555"
        val service = HttpTransportService(transportApi, api)

        val uuid = java.util.UUID.fromString(id)
        val pickupLeg = com.ashapps.convene.data.model.TransportLeg.PICKUP
        val dropLeg = com.ashapps.convene.data.model.TransportLeg.DROP
        fun dto(pickup: String, drop: String = "null", derived: String = "OPEN") =
            """{"data":{"id":"$id","org_id":"$transportOrg","derived_status":"$derived",
            "guest_name":"Meera","guest_email":"meera@example.com",
            "pickup":$pickup,"drop":$drop,"provisional_password":"temp-once"},"error":null}"""
        val scheduled = """{"status":"SCHEDULED","location":"AIRPORT","expected_at":"2026-09-21T10:00:00Z"}"""

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"requests":[{"id":"$id","org_id":"$transportOrg","derived_status":"OPEN",
                "guest_name":"Meera","pickup":{"status":"ALLOTTED","location":"AB3_FRONT_DESK",
                "expected_at":"2026-09-21T10:00:00Z","cab_type":"COLLEGE",
                "fleet":{"registration_number":"TN 09","driver_name":"Kumar","driver_contact":"+91 1","car_model":"Innova"}},
                "drop":null}]},"error":null}""",
            ),
        )
        val listed = service.fetchRequests().single()
        assertEquals(com.ashapps.convene.data.model.TransportDerivedStatus.OPEN, listed.status)
        assertEquals(com.ashapps.convene.data.model.LegStatus.ALLOTTED, listed.pickup!!.status)
        assertEquals(com.ashapps.convene.data.model.TransportLocation.AB3_FRONT_DESK, listed.pickup!!.location)
        assertEquals(com.ashapps.convene.data.model.CabType.COLLEGE, listed.pickup!!.cabType)
        assertEquals("Kumar", listed.pickup!!.fleet!!.driverName)
        assertNull(listed.drop)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(MockResponse().setBody(dto(scheduled)))
        val created = service.create(
            com.ashapps.convene.data.model.CabRequestDraft(
                guestName = "Meera",
                guestEmail = "Meera@Example.com",
                pickup = com.ashapps.convene.data.model.LegSchedule(
                    com.ashapps.convene.data.model.TransportLocation.AIRPORT,
                    1_779_000_000_000L,
                ),
            ),
        )
        assertEquals("temp-once", created.provisionalPassword)
        assertEquals(id, created.requestId.toString())
        val createReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(createReq.path!!.contains("/transport/new"))
        val createBody = createReq.body.readUtf8()
        assertTrue(createBody.contains("\"guest_email\":\"meera@example.com\""))
        assertTrue(createBody.contains("\"pickup\":{\"location\":\"AIRPORT\""))
        assertFalse(createBody.contains("\"drop\""))

        server.enqueue(MockResponse().setBody(dto(scheduled)))
        service.allot(
            uuid,
            pickupLeg,
            com.ashapps.convene.data.model.CabType.PRIVATE,
            com.ashapps.convene.data.model.TransportFleetAssignment("TN 09 AB 1234", "Kumar", "+91", "Innova"),
        )
        val allotReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(allotReq.path!!.contains("/allot"))
        val allotBody = allotReq.body.readUtf8()
        assertTrue(allotBody.contains("\"leg\":\"pickup\""))
        assertTrue(allotBody.contains("\"cab_type\":\"PRIVATE\""))

        server.enqueue(MockResponse().setBody(dto(scheduled)))
        service.unallot(uuid, pickupLeg)
        val clearReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("PATCH", clearReq.method)
        assertEquals("""{"leg":"pickup","status":"SCHEDULED"}""", clearReq.body.readUtf8())

        server.enqueue(MockResponse().setBody(dto(scheduled)))
        service.complete(uuid, pickupLeg, 42.5)
        assertEquals(
            """{"leg":"pickup","status":"DONE","distance_km":42.5}""",
            server.takeRequest(2, TimeUnit.SECONDS)!!.body.readUtf8(),
        )

        server.enqueue(MockResponse().setBody(dto(scheduled)))
        service.cancel(uuid, dropLeg, "Plans changed")
        assertEquals(
            """{"leg":"drop","status":"CANCELLED","cancellation_reason":"Plans changed"}""",
            server.takeRequest(2, TimeUnit.SECONDS)!!.body.readUtf8(),
        )

        server.enqueue(MockResponse().setBody(dto(scheduled)))
        service.schedule(
            uuid,
            dropLeg,
            com.ashapps.convene.data.model.LegSchedule(
                com.ashapps.convene.data.model.TransportLocation.RAILWAY_STATION,
                1_779_000_000_000L,
            ),
        )
        val scheduleBody = server.takeRequest(2, TimeUnit.SECONDS)!!.body.readUtf8()
        assertTrue(scheduleBody.startsWith("""{"leg":"drop","schedule":{"location":"RAILWAY_STATION""""))
        assertFalse(scheduleBody.contains("\"status\""))

        server.enqueue(MockResponse().setBody(dto(scheduled)))
        service.reopen(uuid, dropLeg, keepCab = false)
        assertEquals(
            """{"leg":"drop","status":"SCHEDULED"}""",
            server.takeRequest(2, TimeUnit.SECONDS)!!.body.readUtf8(),
        )
    }

    @Test
    fun transport_selfFetchNoneThenBook() = runTest {
        val service = HttpTransportService(transportApi, api)
        val id = "0198c2d1-0000-7000-8000-000000000556"

        server.enqueue(MockResponse().setBody("""{"data":{"request":null},"error":null}"""))
        assertNull(service.fetchMine())
        val getReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("GET", getReq.method)
        assertTrue(getReq.path!!.endsWith("/transport/self"))

        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"data":{"id":"$id","derived_status":"OPEN","guest_name":"Meera","guest_email":"meera@example.com",
                "pickup":{"status":"SCHEDULED","location":"GOOGLE_MAPS_URL","maps_url":"https://maps.app.goo.gl/x",
                "expected_at":"2026-09-27T10:00:00Z"},"drop":null},"error":null}""",
            ),
        )
        val booked = service.createMine(
            com.ashapps.convene.data.model.CabRequestDraft(
                guestName = " Meera ",
                guestEmail = "",
                notes = "  ",
                pickup = com.ashapps.convene.data.model.LegSchedule(
                    com.ashapps.convene.data.model.TransportLocation.GOOGLE_MAPS_URL,
                    1_779_000_000_000L,
                    mapsUrl = "https://maps.app.goo.gl/x",
                ),
            ),
        )
        assertEquals("https://maps.app.goo.gl/x", booked.pickup!!.mapsUrl)
        val postReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", postReq.method)
        assertTrue(postReq.path!!.endsWith("/transport/self"))
        val body = postReq.body.readUtf8()
        assertTrue(body.startsWith("""{"guest_name":"Meera","pickup":{"location":"GOOGLE_MAPS_URL""""))
        assertFalse(body.contains("guest_email"))
        assertFalse(body.contains("notes"))
    }

    @Test
    fun transport_selfAddDropThenCancelIt() = runTest {
        val service = HttpTransportService(transportApi, api)
        val id = "0198c2d1-0000-7000-8000-000000000557"
        val pickup = """"pickup":{"status":"SCHEDULED","location":"AIRPORT","expected_at":"2026-09-27T10:00:00Z"}"""

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","derived_status":"OPEN","guest_name":"Meera","guest_email":"m@example.com",
                $pickup,"drop":{"status":"SCHEDULED","location":"RAILWAY_STATION","expected_at":"2026-09-29T10:00:00Z"}},"error":null}""",
            ),
        )
        val added = service.scheduleMine(
            com.ashapps.convene.data.model.TransportLeg.DROP,
            com.ashapps.convene.data.model.LegSchedule(
                com.ashapps.convene.data.model.TransportLocation.RAILWAY_STATION,
                1_790_000_000_000L,
            ),
        )
        assertEquals(com.ashapps.convene.data.model.LegStatus.SCHEDULED, added.drop!!.status)
        val patch = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("PATCH", patch.method)
        assertTrue(patch.path!!.endsWith("/transport/self"))
        val patchBody = patch.body.readUtf8()
        assertTrue(patchBody.startsWith("""{"leg":"drop","schedule":{"location":"RAILWAY_STATION""""))
        assertFalse(patchBody.contains("status"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","derived_status":"OPEN","guest_name":"Meera","guest_email":"m@example.com",
                $pickup,"drop":{"status":"CANCELLED","location":"RAILWAY_STATION","expected_at":"2026-09-29T10:00:00Z",
                "cancellation_reason":"Plans changed"}},"error":null}""",
            ),
        )
        val cancelled = service.cancelMine(com.ashapps.convene.data.model.TransportLeg.DROP, " Plans changed ")
        assertEquals(com.ashapps.convene.data.model.LegStatus.CANCELLED, cancelled.drop!!.status)
        val cancel = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("PATCH", cancel.method)
        assertEquals(
            """{"leg":"drop","status":"CANCELLED","cancellation_reason":"Plans changed"}""",
            cancel.body.readUtf8(),
        )
    }

    @Test
    fun transport_selfChangeRequestThenWithdraw() = runTest {
        val service = HttpTransportService(transportApi, api)
        val id = "0198c2d1-0000-7000-8000-000000000557"
        val responseWithChange = """{"data":{"id":"$id","derived_status":"OPEN","guest_name":"Meera",
            "pickup":{"status":"ALLOTTED","location":"AIRPORT","expected_at":"2026-09-27T10:00:00Z",
            "cab_type":"COLLEGE","fleet":{"registration_number":"TN 09","driver_name":"Kumar",
            "driver_contact":"+91","car_model":"Innova"},
            "change_request":{"intent":"RESCHEDULE","message":"Flight delayed",
            "proposed_schedule":{"location":"AIRPORT","expected_at":"2026-09-27T14:00:00Z"},
            "requested_at":"2026-09-27T08:00:00Z"}},"drop":null},"error":null}"""
        val responseClear = """{"data":{"id":"$id","derived_status":"OPEN","guest_name":"Meera",
            "pickup":{"status":"ALLOTTED","location":"AIRPORT","expected_at":"2026-09-27T10:00:00Z",
            "cab_type":"COLLEGE","fleet":{"registration_number":"TN 09","driver_name":"Kumar",
            "driver_contact":"+91","car_model":"Innova"}},"drop":null},"error":null}"""

        server.enqueue(MockResponse().setBody(responseWithChange))
        val asked = service.requestChangeMine(
            com.ashapps.convene.data.model.TransportLeg.PICKUP,
            com.ashapps.convene.data.model.ChangeRequestIntent.RESCHEDULE,
            "Flight delayed",
            com.ashapps.convene.data.model.LegSchedule(
                com.ashapps.convene.data.model.TransportLocation.AIRPORT,
                1_779_014_400_000L,
            ),
        )
        assertEquals(com.ashapps.convene.data.model.ChangeRequestIntent.RESCHEDULE, asked.pickup!!.changeRequest!!.intent)
        assertEquals("Flight delayed", asked.pickup!!.changeRequest!!.message)
        val post = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", post.method)
        assertTrue(post.path!!.endsWith("/transport/self/change-request"))
        val body = post.body.readUtf8()
        assertTrue(body.contains("\"intent\":\"RESCHEDULE\""))
        assertTrue(body.contains("\"leg\":\"pickup\""))
        assertTrue(body.contains("\"proposed_schedule\""))
        assertFalse(body.contains("campus_location"))

        server.enqueue(MockResponse().setBody(responseClear))
        val withdrawn = service.withdrawChangeMine(com.ashapps.convene.data.model.TransportLeg.PICKUP)
        assertNull(withdrawn.pickup!!.changeRequest)
        val delete = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("DELETE", delete.method)
        assertTrue(delete.path!!.contains("/transport/self/change-request"))
        assertTrue(delete.path!!.contains("leg=pickup"))
    }

    @Test
    fun accommodation_listCreateRoomAllotMe() = runTest {
        val poolId = "0198c2d1-0000-7000-8000-000000000301"
        val roomId = "0198c2d1-0000-7000-8000-000000000312"
        val allotId = "0198c2d1-0000-7000-8000-000000000313"
        val service = HttpAccommodationService(accommodationApi, api)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"pools":[{"id":"$poolId","name":"North Residency","location":"Gate 2",
                "status":"READY","rooms":[]}]},"error":null}""",
            ),
        )
        val pools = service.fetchPools()
        assertEquals(1, pools.size)
        assertEquals("North Residency", pools[0].name)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$roomId","pool_id":"$poolId","number":"N-101","floor":"Ground",
                "room_type":"TWIN","capacity":2,"available_beds":2,"allotments":[]},"error":null}""",
            ),
        )
        val room = service.createRoom(
            java.util.UUID.fromString(poolId),
            com.ashapps.convene.data.model.AccommodationRoomDraft("N-101", "Ground"),
        )
        assertEquals("N-101", room.number)
        assertTrue(server.takeRequest(2, TimeUnit.SECONDS)!!.path!!.contains("/rooms"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$allotId","room_id":"$roomId","guest_name":"Ananya",
                "guest_email":"ananya@example.com","check_in_at":"2026-09-21T14:00:00Z",
                "check_out_at":"2026-09-24T11:00:00Z","provisional_password":"temp-once"},
                "error":null}""",
            ),
        )
        val allotted = service.assignGuest(
            java.util.UUID.fromString(poolId),
            java.util.UUID.fromString(roomId),
            com.ashapps.convene.data.model.BedAllotDraft(
                guestName = "Ananya",
                guestEmail = "ananya@example.com",
                checkInAt = 1_779_000_000_000L,
                checkOutAt = 1_779_259_200_000L,
            ),
        )
        assertEquals("temp-once", allotted.provisionalPassword)
        val allotReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(allotReq.path!!.contains("/allot"))
        assertTrue(allotReq.body.readUtf8().contains("guest_email"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"state":"REQUESTED","check_in_at":"2026-09-21T14:00:00Z",
                "check_out_at":"2026-09-24T11:00:00Z"},"error":null}""",
            ),
        )
        val me = service.fetchMyStatus()
        assertEquals(com.ashapps.convene.data.model.SelfAccommodationState.REQUESTED, me.state)
        assertNull(me.poolName)
    }

    @Test
    fun event_listDetailEntries() = runTest {
        val eventId = "0198c2d1-0000-7000-8000-000000000401"
        val venueId = "0198c2d1-0000-7000-8000-000000000402"
        val regId = "0198c2d1-0000-7000-8000-000000000403"
        val entryId = "0198c2d1-0000-7000-8000-000000000404"
        val service = HttpEventService(eventApi, api)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"events":[{"id":"$eventId","venue_id":"$venueId","venue_name":"Main Hall",
                "name":"Opening Keynote","description":"Welcome","start_at":"2026-09-21T10:00:00Z",
                "end_at":"2026-09-21T11:00:00Z","speaker_count":1,
                "latest_status":{"message":"Doors open"}}]},"error":null}""",
            ),
        )
        val listed = service.fetchEvents()
        assertEquals(1, listed.size)
        assertEquals("Opening Keynote", listed[0].event.name)
        assertEquals("Doors open", listed[0].event.statusSummary)
        assertEquals("Main Hall", listed[0].venueName)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$eventId","venue_id":"$venueId","venue_name":"Main Hall",
                "name":"Opening Keynote","start_at":"2026-09-21T10:00:00Z","end_at":"2026-09-21T11:00:00Z",
                "speaker_count":1,"speakers":[{"id":"0198c2d1-0000-7000-8000-000000000405",
                "name":"Dr Meera","email":"meera@example.com","title":"Keynote",
                "transport":{"status":"ALLOTTED"},"accommodation":{"state":"ALLOTTED",
                "room_number":"S-1"}}]},"error":null}""",
            ),
        )
        val detail = service.fetchEvent(java.util.UUID.fromString(eventId))
        assertEquals(1, detail.event.speakers.size)
        assertEquals("ALLOTTED", detail.event.speakers[0].transportStatus)
        assertTrue(server.takeRequest(2, TimeUnit.SECONDS)!!.path!!.contains(eventId))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"registrations":[{"id":"$regId","event_id":"$eventId",
                "name":"Priya","email":"priya@example.com","organization":"Amrita"}]},"error":null}""",
            ),
        )
        val roster = service.fetchRegisteredAttendees(java.util.UUID.fromString(eventId))
        assertEquals("Priya", roster.single().name)
        assertTrue(server.takeRequest(2, TimeUnit.SECONDS)!!.path!!.contains("/registration"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"entries":[{"id":"$entryId","event_id":"$eventId","kind":"AD_HOC",
                "attendee_name":"Walk In","email":"walk@example.com","entered_by":"gate"}]},
                "error":null}""",
            ),
        )
        val created = service.addAdHocEntry(
            java.util.UUID.fromString(eventId),
            com.ashapps.convene.data.model.EventEntryDraft("Walk In", "walk@example.com"),
            "Gate desk",
        )
        assertEquals("Walk In", created.attendeeName)
        val entryReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(entryReq.path!!.contains("/entry"))
        assertTrue(entryReq.body.readUtf8().contains("AD_HOC"))

        val newRegId = "0198c2d1-0000-7000-8000-000000000406"
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$newRegId","event_id":"$eventId","name":"Arun",
                "email":"arun@example.com","organization":"Amrita"},"error":null}""",
            ),
        )
        val added = service.createRegistration(
            java.util.UUID.fromString(eventId),
            name = "Arun",
            email = "arun@example.com",
            organization = "Amrita",
        )
        assertEquals("Arun", added.name)
        assertEquals("arun@example.com", added.email)
        val registerReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", registerReq.method)
        assertTrue(registerReq.path!!.contains("/registration"))
        assertTrue(registerReq.body.readUtf8().contains("arun@example.com"))
    }

    @Test
    fun staffDirectory_listCreatePatchDelete() = runTest {
        val hallOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Hall)
        val userId = "01a0bf4a-e4ac-71ec-b626-cab179338bfa"
        val staffApi = retrofit.create(StaffApi::class.java)
        val service = com.ashapps.convene.data.service.HttpStaffService(staffApi, api)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"users":[{"id":"$userId","name":"E2E Staff","email":"staff@example.com",
                "phone":"+919999","state":"active","orgs":[{"org_id":"$hallOrg","org_slug":"hall",
                "role":"member"}]}]},"error":null}""",
            ),
        )
        val listed = service.listMembers(query = "E2E", orgId = hallOrg)
        assertEquals(1, listed.size)
        assertEquals("E2E Staff", listed[0].name)
        assertTrue(listed[0].verticals.contains(com.ashapps.convene.data.model.Vertical.HALL))
        val listReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(listReq.path!!.contains("/staff"))
        assertTrue(listReq.path!!.contains("org_id=$hallOrg"))
        assertTrue(listReq.path!!.contains("q=E2E"))

        server.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setBody(
                    """{"data":null,"error":{"type":"ERR_KIND_NOT_EXIST",
                    "code":"ERR_CODE_RESOURCE_NOT_FOUND",
                    "description":{"message":"Not found"}}}""",
                ),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$userId","name":"New Staff","email":"new@example.com",
                "phone":"+91111","state":"active","orgs":[{"org_id":"$hallOrg","org_slug":"hall",
                "role":"member"}],"provisional_password":"temp"},"error":null}""",
            ),
        )
        val createResult = service.saveMember(
            com.ashapps.convene.data.model.StaffMember(
                name = "New Staff",
                email = "New@Example.com",
                phone = "+91111",
                category = com.ashapps.convene.data.model.StaffCategory.OTHER,
                memberships = listOf(
                    com.ashapps.convene.data.model.StaffOrgMembership(
                        com.ashapps.convene.data.model.Vertical.HALL,
                    ),
                ),
            ),
        )
        assertEquals("temp", createResult.provisionalPassword)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)
        val createReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", createReq.method)
        val createBody = createReq.body.readUtf8()
        assertTrue(createBody.contains("new@example.com"))
        assertTrue(createBody.contains("+91111"))
        assertTrue(createBody.contains(hallOrg))
        assertTrue(createBody.contains("\"org_role\":\"member\""))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$userId","name":"E2E Staff","email":"staff@example.com",
                "state":"active","orgs":[{"org_id":"$hallOrg","org_slug":"hall","role":"member"}]},
                "error":null}""",
            ),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$userId","name":"E2E Staff","email":"staff@example.com",
                "state":"active","orgs":[{"org_id":"$hallOrg","org_slug":"hall","role":"member"}]},
                "error":null}""",
            ),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$userId","name":"Renamed Staff","email":"staff@example.com",
                "phone":"+92222","state":"active","orgs":[{"org_id":"$hallOrg","org_slug":"hall",
                "role":"member"}]},"error":null}""",
            ),
        )
        val patchResult = service.saveMember(
            com.ashapps.convene.data.model.StaffMember(
                id = java.util.UUID.fromString(userId),
                name = "Renamed Staff",
                email = "staff@example.com",
                phone = "+92222",
                category = com.ashapps.convene.data.model.StaffCategory.OTHER,
                memberships = listOf(
                    com.ashapps.convene.data.model.StaffOrgMembership(
                        com.ashapps.convene.data.model.Vertical.HALL,
                    ),
                ),
            ),
        )
        assertNull(patchResult.provisionalPassword)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)
        val patchReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("PATCH", patchReq.method)
        val patchBody = patchReq.body.readUtf8()
        assertTrue(patchBody.contains("Renamed Staff"))
        assertTrue(patchBody.contains("+92222"))
        assertFalse(patchBody.contains("staff@example.com"))

        server.enqueue(MockResponse().setBody("""{"data":{"deleted":true},"error":null}"""))
        service.deleteMember(java.util.UUID.fromString(userId))
        assertEquals("DELETE", server.takeRequest(2, TimeUnit.SECONDS)!!.method)
    }

    @Test
    fun staffDirectory_unauthorized_mapsApiFailure() = runTest {
        val staffApi = retrofit.create(StaffApi::class.java)
        val service = com.ashapps.convene.data.service.HttpStaffService(staffApi, api)
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody(
                    """{"data":null,"error":{"type":"ERR_KIND_UNAUTHORIZED",
                    "code":"ERR_CODE_DEF_INTERNAL","description":{}}}""",
                ),
        )
        try {
            service.listMembers()
            error("expected ApiException")
        } catch (e: ApiException) {
            assertTrue(e.failure is ApiFailure.Unauthorized)
        }
    }

    @Test
    fun poster_createSubmitApprove_andOptionalReviewStayInReview() = runTest {
        val posterApi = retrofit.create(PosterApi::class.java)
        val service = com.ashapps.convene.data.service.HttpPosterService(posterApi, api, ObjectStoreUploader(OkHttpClient()))
        val lineage = "d1000002-0000-4000-8000-000000000002"
        val optionalUser = "a1000002-0000-4000-8000-000000000002"

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"posters":[{"id":"$lineage","version":1,"title":"Stage",
                "poster_type":"BACKDROP","status":"DRAFT"}]},"error":null}""",
            ),
        )
        assertEquals(1, service.fetchPosters().size)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$lineage","version":1,"title":"Stage backdrop",
                "poster_type":"BACKDROP","status":"DRAFT",
                "review_summary":{"pr_admin_approval_required":true,"pr_admin_approved":false},
                "reviewers":[]},"error":null}""",
            ),
        )
        val created = service.createPoster(
            com.ashapps.convene.data.model.PosterDraft(
                title = "Stage backdrop",
                details = "x",
                posterType = com.ashapps.convene.data.model.PosterType.BACKDROP,
            ),
            "PR desk",
        )
        assertEquals("DRAFT", created.status.name)
        assertEquals("POST", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$lineage","version":1,"title":"Stage backdrop",
                "poster_type":"BACKDROP","status":"IN_REVIEW",
                "review_summary":{"pr_admin_approval_required":true,"pr_admin_approved":false},
                "reviewers":[]},"error":null}""",
            ),
        )
        assertEquals(
            com.ashapps.convene.data.model.PosterStatus.IN_REVIEW,
            service.submitPoster(java.util.UUID.fromString(lineage)).status,
        )

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$lineage","version":1,"title":"Stage backdrop",
                "poster_type":"BACKDROP","status":"IN_REVIEW",
                "review_summary":{"pr_admin_approval_required":true,"pr_admin_approved":false},
                "reviewers":[{"user_id":"$optionalUser","name":"Bob","kind":"OPTIONAL","status":"PENDING"}]
                },"error":null}""",
            ),
        )
        val withReviewer = service.addReviewers(
            java.util.UUID.fromString(lineage),
            listOf(java.util.UUID.fromString(optionalUser)),
        )
        assertEquals(1, withReviewer.reviewers.size)
        assertEquals("OPTIONAL", withReviewer.reviewers.first().kind.name)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$lineage","version":1,"title":"Stage backdrop",
                "poster_type":"BACKDROP","status":"IN_REVIEW",
                "review_summary":{"pr_admin_approval_required":true,"pr_admin_approved":false},
                "reviewers":[{"user_id":"$optionalUser","name":"Bob","kind":"OPTIONAL","status":"APPROVED"}]
                },"error":null}""",
            ),
        )
        val afterOptional = service.approvePoster(java.util.UUID.fromString(lineage))
        assertEquals(com.ashapps.convene.data.model.PosterStatus.IN_REVIEW, afterOptional.status)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$lineage","version":1,"title":"Stage backdrop",
                "poster_type":"BACKDROP","status":"APPROVED",
                "review_summary":{"pr_admin_approval_required":true,"pr_admin_approved":true},
                "reviewers":[
                  {"user_id":"$optionalUser","name":"Bob","kind":"OPTIONAL","status":"APPROVED"},
                  {"user_id":"a1000001-0000-4000-8000-000000000001","name":"Ada","kind":"PR_ADMIN","status":"APPROVED"}
                ]},"error":null}""",
            ),
        )
        assertEquals(
            com.ashapps.convene.data.model.PosterStatus.APPROVED,
            service.approvePoster(java.util.UUID.fromString(lineage)).status,
        )
    }

    @Test
    fun poster_reject_andAttachmentRefresh() = runTest {
        val posterApi = retrofit.create(PosterApi::class.java)
        val service = com.ashapps.convene.data.service.HttpPosterService(posterApi, api, ObjectStoreUploader(OkHttpClient()))
        val lineage = "d1000002-0000-4000-8000-000000000002"
        val attachmentId = "a1000001-0000-4000-8000-000000000099"

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$lineage","version":2,"title":"Stage",
                "poster_type":"BACKDROP","status":"REJECTED","rejection_reason":"Fix colors",
                "review_summary":{"pr_admin_approval_required":true,"pr_admin_approved":false}
                },"error":null}""",
            ),
        )
        val rejected = service.rejectPoster(java.util.UUID.fromString(lineage), "Fix colors")
        assertEquals("Fix colors", rejected.rejectionReason)
        val rejectReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(rejectReq.body.readUtf8().contains("Fix colors"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$attachmentId","name":"art.png","kind":"IMAGE",
                "download_url":"http://localhost:9000/bucket/art.png",
                "expires_at":"2099-01-01T00:00:00Z"},"error":null}""",
            ),
        )
        val download = service.refreshAttachmentDownload(
            java.util.UUID.fromString(lineage),
            java.util.UUID.fromString(attachmentId),
        )
        // Keep signed host in the model; emulator rewrite + Host header happen at image load.
        assertTrue(download.downloadUrl.contains("localhost:9000"))
        val prepared = preparePresignedUrl(download.downloadUrl)
        assertEquals("http://10.0.2.2:9000/bucket/art.png", prepared?.url)
        assertEquals("localhost:9000", prepared?.signedHostHeader)
    }

    @Test
    fun poster_approveForbidden_mapsApiFailure() = runTest {
        val posterApi = retrofit.create(PosterApi::class.java)
        val service = com.ashapps.convene.data.service.HttpPosterService(posterApi, api, ObjectStoreUploader(OkHttpClient()))
        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody(
                    """{"data":null,"error":{"type":"ERR_KIND_FORBIDDEN",
                    "code":"ERR_CODE_DEF_INTERNAL",
                    "description":{"message":"Not allowed"}}}""",
                ),
        )
        try {
            service.approvePoster(java.util.UUID.fromString("d1000002-0000-4000-8000-000000000002"))
            error("expected ApiException")
        } catch (e: ApiException) {
            assertTrue(e.failure is ApiFailure.Forbidden)
        }
    }

    @Test
    fun poster_idCardSendsAudienceType() = runTest {
        val posterApi = retrofit.create(PosterApi::class.java)
        val service = com.ashapps.convene.data.service.HttpPosterService(
            posterApi,
            api,
            ObjectStoreUploader(OkHttpClient()),
        )
        val lineage = "d1000003-0000-4000-8000-000000000003"
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$lineage","version":1,"title":"Delegate badge",
                "poster_type":"ID_CARD","audience_type":"STUDENT","status":"DRAFT"},"error":null}""",
            ),
        )
        val created = service.createPoster(
            com.ashapps.convene.data.model.PosterDraft(
                title = "Delegate badge",
                details = "ID",
                posterType = com.ashapps.convene.data.model.PosterType.ID_CARD,
                audienceType = "STUDENT",
            ),
            "PR desk",
        )
        assertEquals(com.ashapps.convene.data.model.PosterType.ID_CARD, created.posterType)
        assertEquals("STUDENT", created.audienceType)
        val req = server.takeRequest(2, TimeUnit.SECONDS)!!
        val body = req.body.readUtf8()
        assertTrue(body.contains("ID_CARD"))
        assertTrue(body.contains("STUDENT"))
    }

    @Test
    fun procurement_createSubmitApprove_andBillUpload() = runTest {
        val procurementApi = retrofit.create(ProcurementApi::class.java)
        val objectStore = ObjectStoreUploader(OkHttpClient())
        val service = com.ashapps.convene.data.service.HttpFinanceService(procurementApi, api, objectStore)
        val id = "f1000001-0000-4000-8000-000000000001"
        val billId = "f1000002-0000-4000-8000-000000000002"
        val hallOrg = OrgCatalog.bySlug.getValue(AccessRulesOrg.Hall)
        val financeUser = "a1000001-0000-4000-8000-000000000001"
        val hallUser = "a1000002-0000-4000-8000-000000000002"

        server.enqueue(
            MockResponse().setBody(
                """{"data":[{"id":"$id","title":"Rig","status":"DRAFT",
                "vertical_org_id":"$hallOrg","amount_cents":12500,
                "review_summary":{"mandatory_done":false,"finance_approved":false}}],"error":null}""",
            ),
        )
        assertEquals(1, service.fetchProcurements().size)
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","title":"Stage lighting","status":"DRAFT",
                "vertical_org_id":"$hallOrg","amount_cents":12500,
                "description":"e2e","review_summary":{"mandatory_done":false,"finance_approved":false},
                "timeline":[],"bills":[]},"error":null}""",
            ),
        )
        val created = service.createProcurement(
            com.ashapps.convene.data.model.ProcurementDraft(
                title = "Stage lighting",
                description = "e2e",
                verticalOrgId = hallOrg,
                amountCents = 12_500,
            ),
        )
        assertEquals(com.ashapps.convene.data.model.FinanceWorkflowStatus.DRAFT, created.status)
        assertEquals(12_500L, created.amount.paise)
        assertEquals("POST", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","title":"Stage lighting","status":"IN_REVIEW",
                "vertical_org_id":"$hallOrg","amount_cents":12500,
                "reviewers":[{"user_id":"$financeUser","name":"Fin","kind":"MANDATORY",
                "org_slug":"finance","role_name":"admin","stage":0,"status":"PENDING"}],
                "review_summary":{"mandatory_done":false,"finance_approved":false,"current_stage":0}
                },"error":null}""",
            ),
        )
        val submitted = service.submitProcurement(
            java.util.UUID.fromString(id),
            listOf(
                com.ashapps.convene.data.model.StageAssignee(0, java.util.UUID.fromString(financeUser)),
                com.ashapps.convene.data.model.StageAssignee(1, java.util.UUID.fromString(hallUser)),
            ),
        )
        assertEquals(com.ashapps.convene.data.model.FinanceWorkflowStatus.IN_REVIEW, submitted.status)
        assertEquals(1, submitted.reviewers.size)
        assertEquals("POST", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","title":"Stage lighting","status":"APPROVED",
                "vertical_org_id":"$hallOrg","amount_cents":12500,
                "review_summary":{"mandatory_done":true,"finance_approved":true}},"error":null}""",
            ),
        )
        assertEquals(
            com.ashapps.convene.data.model.FinanceWorkflowStatus.APPROVED,
            service.approveProcurement(java.util.UUID.fromString(id)).status,
        )
        assertEquals("POST", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        val putUrl = server.url("/object-store/quote.png").toString()
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"bill_id":"$billId","storage_key":"procurement/$id/bills/${billId}_quote.png",
                "url":"$putUrl","method":"PUT",
                "headers":{"Content-Type":["image/png"]},
                "expires_at":"2099-01-01T00:00:00Z"},"error":null}""",
            ),
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(""))
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"data":{"id":"$billId","procurement_id":"$id","file_name":"quote.png",
                "file_type":"image/png","amount_cents":5000,"status":"DRAFT",
                "download_url":"http://localhost:9000/bucket/quote.png?X-Amz-SignedHeaders=host",
                "expires_at":"2099-01-01T00:00:00Z"},"error":null}""",
            ),
        )
        val bill = service.uploadBill(
            com.ashapps.convene.data.model.BillUploadDraft(
                procurementId = java.util.UUID.fromString(id),
                bytes = byteArrayOf(1, 2, 3),
                fileName = "quote.png",
                mimeType = "image/png",
                amountCents = 5_000,
            ),
        )
        assertEquals("quote.png", bill.fileName)
        assertEquals(com.ashapps.convene.data.model.BillStatus.DRAFT, bill.status)
        assertTrue(bill.downloadUrl!!.contains("localhost:9000"))
        val presignReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", presignReq.method)
        assertTrue(presignReq.path!!.contains("/bills/presign"))
        assertTrue(presignReq.body.readUtf8().contains("quote.png"))
        val putReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("PUT", putReq.method)
        assertTrue(putReq.path!!.contains("/object-store/"))
        assertEquals("image/png", putReq.getHeader("Content-Type"))
        val confirmReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", confirmReq.method)
        assertTrue(confirmReq.path!!.contains("/bills/confirm"))
        assertTrue(confirmReq.body.readUtf8().contains(billId))
    }

    @Test
    fun procurement_approveForbidden_mapsApiFailure() = runTest {
        val procurementApi = retrofit.create(ProcurementApi::class.java)
        val objectStore = ObjectStoreUploader(OkHttpClient())
        val service = com.ashapps.convene.data.service.HttpFinanceService(procurementApi, api, objectStore)
        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody(
                    """{"data":null,"error":{"type":"ERR_KIND_FORBIDDEN",
                    "code":"ERR_CODE_DEF_INTERNAL",
                    "description":{"message":"Not allowed"}}}""",
                ),
        )
        try {
            service.approveProcurement(java.util.UUID.fromString("f1000001-0000-4000-8000-000000000001"))
            error("expected ApiException")
        } catch (e: ApiException) {
            assertTrue(e.failure is ApiFailure.Forbidden)
        }
    }

    @Test
    fun procurement_summaryAndDispatch() = runTest {
        val procurementApi = retrofit.create(ProcurementApi::class.java)
        val objectStore = ObjectStoreUploader(OkHttpClient())
        val service = com.ashapps.convene.data.service.HttpFinanceService(procurementApi, api, objectStore)
        val id = "f1000001-0000-4000-8000-000000000001"
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"income_rupees":2500000,"available_rupees":2400000,
                "pending_dispatch_rupees":84200,"dispatched_rupees":0},"error":null}""",
            ),
        )
        val summary = service.fetchSummary()
        assertEquals(2_500_000L, summary.incomeRupees)
        assertEquals(84_200L, summary.pendingDispatchRupees)
        assertTrue(server.takeRequest(2, TimeUnit.SECONDS)!!.path!!.contains("/procurement/summary"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$id","title":"Volunteer catering","status":"APPROVED",
                "amount_cents":8420000,"settlement":"dispatched","dispatched_cents":8420000,
                "pending_dispatch_cents":0},"error":null}""",
            ),
        )
        val dispatched = service.dispatch(java.util.UUID.fromString(id), 8_420_000)
        assertEquals(com.ashapps.convene.data.model.FinanceSettlement.DISPATCHED, dispatched.settlement)
        val dispatchReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", dispatchReq.method)
        assertTrue(dispatchReq.path!!.contains("/dispatch"))
        assertTrue(dispatchReq.body.readUtf8().contains("amount_cents"))

        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody(
                    """{"data":null,"error":{"type":"ERR_KIND_FORBIDDEN",
                    "code":"ERR_CODE_DEF_INTERNAL",
                    "description":{"message":"Not allowed"}}}""",
                ),
        )
        try {
            service.undispatch(java.util.UUID.fromString(id), 8_420_000)
            error("expected ApiException")
        } catch (e: ApiException) {
            assertTrue(e.failure is ApiFailure.Forbidden)
        }
    }

    @Test
    fun users_registrationsSyncAndForbidden() = runTest {
        val usersApi = retrofit.create(UsersApi::class.java)
        val service = com.ashapps.convene.data.service.HttpUsersService(usersApi, api)
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"registrations":[{"email":"ada@example.com","name":"Ada Lovelace",
                "category":"Paper Authors (ACM)","status":"done",
                "registration_transaction_ids":["COMPUTE26-REG-DEMO"]}]},"error":null}""",
            ),
        )
        val listed = service.listRegistrations(query = "Ada", status = com.ashapps.convene.data.model.RegistrationStatus.DONE)
        assertEquals(1, listed.size)
        assertEquals("Ada Lovelace", listed.single().name)
        assertEquals(
            com.ashapps.convene.data.model.ConferenceRole.PAPER_AUTHOR,
            listed.single().resolvedRole,
        )
        val listReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(listReq.path!!.contains("/users/registrations"))
        assertTrue(listReq.path!!.contains("q=Ada"))

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"pending":1,"done":1,"total":2,"registrations":[
                {"email":"ada@example.com","name":"Ada Lovelace","status":"done"}
                ],"revenue":{"currency":"INR","earned":{"payments":2,"amount":10000,"gst":1800,"amount_with_gst":11800},
                "by_purpose":[],"registration_by_category":[],"receipts":[],
                "failed":{"payments":0,"amount":0,"gst":0,"amount_with_gst":0}}},"error":null}""",
            ),
        )
        val synced = service.sync()
        assertEquals(2, synced.total)
        assertEquals(11_800L, synced.revenue?.earned?.amountWithGst)
        assertEquals("POST", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody(
                    """{"data":null,"error":{"type":"ERR_KIND_FORBIDDEN",
                    "code":"ERR_CODE_DEF_INTERNAL",
                    "description":{"message":"Not allowed"}}}""",
                ),
        )
        try {
            service.revenue()
            error("expected ApiException")
        } catch (e: ApiException) {
            assertTrue(e.failure is ApiFailure.Forbidden)
        }
    }

    @Test
    fun procurement_billVersionsAndReplaceFile() = runTest {
        val procurementApi = retrofit.create(ProcurementApi::class.java)
        val objectStore = ObjectStoreUploader(OkHttpClient())
        val service = com.ashapps.convene.data.service.HttpFinanceService(procurementApi, api, objectStore)
        val lineage = "f1000002-0000-4000-8000-000000000002"
        val nextId = "f1000002-0000-4000-8000-000000000003"
        val putUrl = server.url("/object-store/quote-v2.png").toString()

        server.enqueue(
            MockResponse().setBody(
                """{"data":[
                {"id":"$lineage","lineage_id":"$lineage","version":1,"file_name":"quote.png","status":"DRAFT"},
                {"id":"$nextId","lineage_id":"$lineage","version":2,"file_name":"quote-v2.png","status":"DRAFT"}
                ],"error":null}""",
            ),
        )
        val versions = service.listBillVersions(java.util.UUID.fromString(lineage))
        assertEquals(2, versions.size)
        assertEquals(2, versions.maxOf { it.version })
        assertEquals("GET", server.takeRequest(2, TimeUnit.SECONDS)!!.method)

        server.enqueue(
            MockResponse().setBody(
                """{"data":{"bill_id":"$nextId","storage_key":"procurement/bills/$nextId.png",
                "url":"$putUrl","method":"PUT",
                "headers":{"Content-Type":["image/png"]}},"error":null}""",
            ),
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(""))
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"id":"$nextId","lineage_id":"$lineage","version":2,
                "file_name":"quote-v2.png","file_type":"image/png","status":"DRAFT"},"error":null}""",
            ),
        )
        val replaced = service.replaceBillFile(
            com.ashapps.convene.data.model.BillFileReplaceDraft(
                lineageId = java.util.UUID.fromString(lineage),
                bytes = byteArrayOf(9, 8, 7),
                fileName = "quote-v2.png",
                mimeType = "image/png",
            ),
        )
        assertEquals(2, replaced.version)
        assertEquals("quote-v2.png", replaced.fileName)
        val presign = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(presign.path!!.contains("/file/presign"))
        server.takeRequest(2, TimeUnit.SECONDS)
        val confirm = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertTrue(confirm.path!!.contains("/file/confirm"))
    }
}

private typealias AccessRulesOrg = com.ashapps.convene.access.AccessRules.OrgSlug
