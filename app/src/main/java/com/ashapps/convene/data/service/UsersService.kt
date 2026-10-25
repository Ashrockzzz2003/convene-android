package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.CategoryRevenue
import com.ashapps.convene.data.model.ConferenceRevenue
import com.ashapps.convene.data.model.PurposeRevenue
import com.ashapps.convene.data.model.Registration
import com.ashapps.convene.data.model.RegistrationStatus
import com.ashapps.convene.data.model.RegistrationStay
import com.ashapps.convene.data.model.toRegistrationConferenceRole
import com.ashapps.convene.data.model.RegistrationSyncReport
import com.ashapps.convene.data.model.RevenueMoney
import com.ashapps.convene.data.model.RevenueReceipt
import com.ashapps.convene.data.remote.ApiCategoryRevenueDto
import com.ashapps.convene.data.remote.ApiPurposeRevenueDto
import com.ashapps.convene.data.remote.ApiRegistrationDto
import com.ashapps.convene.data.remote.ApiRevenueDto
import com.ashapps.convene.data.remote.ApiRevenueMoneyDto
import com.ashapps.convene.data.remote.ApiRevenueReceiptDto
import com.ashapps.convene.data.remote.UsersApi
import com.ashapps.convene.data.remote.toConferenceRole
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface UsersService {
    suspend fun listRegistrations(query: String? = null, status: RegistrationStatus? = null): List<Registration>
    suspend fun sync(): RegistrationSyncReport
    suspend fun revenue(): ConferenceRevenue
}

@Singleton
class HttpUsersService @Inject constructor(
    private val api: UsersApi,
    private val handler: ApiHandler,
) : UsersService {
    override suspend fun listRegistrations(query: String?, status: RegistrationStatus?): List<Registration> =
        handler.runCatching {
            handler.unwrap(
                api.listRegistrations(
                    q = query?.trim()?.ifBlank { null },
                    status = status?.toApiValue(),
                ),
            ).registrations.map { it.toRegistration() }
        }

    override suspend fun sync(): RegistrationSyncReport = handler.runCatching {
        val dto = handler.unwrap(api.sync())
        RegistrationSyncReport(
            pending = dto.pending,
            done = dto.done,
            total = dto.total,
            registrations = dto.registrations.map { it.toRegistration() },
            revenue = dto.revenue?.toConferenceRevenue(),
        )
    }

    override suspend fun revenue(): ConferenceRevenue = handler.runCatching {
        handler.unwrap(api.revenue()).toConferenceRevenue()
    }
}

@Singleton
class MockUsersService @Inject constructor() : UsersService {
    private val lock = Mutex()
    private val people = listOf(
        Registration(
            email = "ada@example.com",
            name = "Ada Lovelace",
            phone = "+910000000000",
            category = "Paper Authors (ACM)",
            status = RegistrationStatus.DONE,
            transactionIds = listOf("COMPUTE26-REG-DEMO"),
            stay = RegistrationStay(
                allotmentId = "mock-allot-1",
                roomId = "mock-room-1",
                status = "CONFIRMED",
                source = "PARTNER",
            ),
        ),
        Registration(
            email = "pending@example.com",
            name = "Pending Guest",
            category = "Working Group",
            status = RegistrationStatus.PENDING,
        ),
        Registration(
            email = "grace@example.com",
            name = "Grace Hopper",
            phone = "+910000000001",
            category = "Keynote Speaker",
            status = RegistrationStatus.DONE,
            transactionIds = listOf("COMPUTE26-REG-KEYNOTE"),
        ),
        Registration(
            email = "volunteer@example.com",
            name = "Campus Volunteer",
            category = "Volunteer",
            status = RegistrationStatus.PENDING,
        ),
    )
    private val mockRevenue = ConferenceRevenue(
        earned = RevenueMoney(2, 10_000, 1_800, 11_800),
        byPurpose = listOf(
            PurposeRevenue("registration", RevenueMoney(1, 6_000, 1_080, 7_080)),
            PurposeRevenue("accommodation", RevenueMoney(1, 4_000, 720, 4_720)),
        ),
        registrationByCategory = listOf(
            CategoryRevenue("Paper Authors (ACM)", RevenueMoney(1, 6_000, 1_080, 7_080)),
        ),
        receipts = listOf(
            RevenueReceipt(
                purpose = "registration",
                category = "Paper Authors (ACM)",
                name = "Ada Lovelace",
                email = "ada@example.com",
                phone = "+910000000000",
                transactionId = "COMPUTE26-REG-DEMO",
                amount = 6_000,
                gst = 1_080,
                amountWithGst = 7_080,
                paidAt = "2026-10-01T10:00:00.000Z",
            ),
            RevenueReceipt(
                purpose = "accommodation",
                category = "Paper Authors (ACM)",
                name = "Ada Lovelace",
                email = "ada@example.com",
                phone = "+910000000000",
                transactionId = "COMPUTE26-STAY-DEMO",
                amount = 4_000,
                gst = 720,
                amountWithGst = 4_720,
                paidAt = "2026-10-02T10:00:00.000Z",
            ),
        ),
        failed = RevenueMoney(1, 2_000, 360, 2_360),
    )

    override suspend fun listRegistrations(query: String?, status: RegistrationStatus?) = lock.withLock {
        DebugMockLatency.maybeDelay(160)
        val needle = query.orEmpty().trim()
        people.filter { status == null || it.status == status }
            .filter {
                needle.isBlank() ||
                    it.name.contains(needle, true) ||
                    it.email.contains(needle, true) ||
                    it.category.contains(needle, true) ||
                    it.roleLabel.contains(needle, true) ||
                    it.transactionIds.any { id -> id.contains(needle, true) }
            }
    }

    override suspend fun sync() = lock.withLock {
        DebugMockLatency.maybeDelay(220)
        RegistrationSyncReport(
            pending = people.count { it.status == RegistrationStatus.PENDING },
            done = people.count { it.status == RegistrationStatus.DONE },
            total = people.size,
            registrations = people,
            revenue = mockRevenue,
        )
    }

    override suspend fun revenue() = lock.withLock {
        DebugMockLatency.maybeDelay(140)
        mockRevenue
    }
}

private fun RegistrationStatus.toApiValue(): String = when (this) {
    RegistrationStatus.PENDING -> "pending"
    RegistrationStatus.DONE -> "done"
}

private fun ApiRegistrationDto.toRegistration(): Registration = Registration(
    email = email,
    name = name,
    phone = phone,
    category = category,
    conferenceRole = conferenceRole.toConferenceRole() ?: category.toRegistrationConferenceRole(),
    status = if (status.equals("done", true)) RegistrationStatus.DONE else RegistrationStatus.PENDING,
    transactionIds = registrationTransactionIds,
    stay = stay?.let {
        RegistrationStay(
            allotmentId = it.allotmentId,
            roomId = it.roomId,
            status = it.status,
            source = it.source,
            checkInAt = it.checkInAt,
            checkOutAt = it.checkOutAt,
        )
    },
)

private fun ApiRevenueMoneyDto.toDomain() = RevenueMoney(payments, amount, gst, amountWithGst)

private fun ApiPurposeRevenueDto.toDomain() =
    PurposeRevenue(purpose, RevenueMoney(payments, amount, gst, amountWithGst))

private fun ApiCategoryRevenueDto.toDomain() =
    CategoryRevenue(category, RevenueMoney(payments, amount, gst, amountWithGst))

private fun ApiRevenueReceiptDto.toDomain() = RevenueReceipt(
    purpose = purpose,
    category = category,
    name = name,
    email = email,
    phone = phone,
    transactionId = transactionId,
    amount = amount,
    gst = gst,
    amountWithGst = amountWithGst,
    paidAt = paidAt,
)

private fun ApiRevenueDto.toConferenceRevenue() = ConferenceRevenue(
    currency = currency,
    earned = earned.toDomain(),
    byPurpose = byPurpose.map { it.toDomain() },
    registrationByCategory = registrationByCategory.map { it.toDomain() },
    receipts = receipts.map { it.toDomain() },
    failed = failed.toDomain(),
)
