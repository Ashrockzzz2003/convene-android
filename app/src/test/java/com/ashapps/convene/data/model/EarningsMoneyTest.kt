package com.ashapps.convene.data.model

import com.ashapps.convene.ui.users.categorySlices
import com.ashapps.convene.ui.users.paymentSlices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EarningsMoneyTest {
    private val receipts = listOf(
        receipt("ada@example.com", "Paper Authors (ACM)", "registration", 6_000, 7_080, "2026-10-01T10:00:00.000Z"),
        receipt("ada@example.com", "Paper Authors (ACM)", "accommodation", 4_000, 4_720, "2026-10-02T10:00:00.000Z"),
        receipt("wei@example.com", "Working Group", "registration", 3_000, 3_540, "2026-10-03T10:00:00.000Z"),
    )
    private val revenue = ConferenceRevenue(
        earned = RevenueMoney(3, 13_000, 2_340, 15_340),
        byPurpose = listOf(
            PurposeRevenue("registration", RevenueMoney(2, 9_000, 1_620, 10_620)),
            PurposeRevenue("accommodation", RevenueMoney(1, 4_000, 720, 4_720)),
        ),
        registrationByCategory = listOf(
            CategoryRevenue("Paper Authors (ACM)", RevenueMoney(1, 6_000, 1_080, 7_080)),
        ),
        receipts = receipts,
    )

    @Test
    fun formatsIndianRupeesWithoutPaise() {
        val formatted = formatRupees(11_800)
        assertTrue(formatted, formatted.contains("11,800") || formatted.contains("11800"))
        assertTrue(formatted, formatted.contains("₹") || formatted.contains("INR"))
    }

    @Test
    fun sumsAndTrendsRespectPurposeAndCategory() {
        assertEquals(15_340L, receipts.takenSum(withGst = true))
        assertEquals(7_080L, receipts.takenSum(withGst = true, purpose = "registration", category = "Paper Authors (ACM)"))
        assertEquals(listOf(7_080L, 11_800L, 15_340L), receipts.cumulativeByDay(withGst = true))
    }

    @Test
    fun paymentAndRoleSlicesFollowWebSplitRules() {
        val payments = paymentSlices(revenue, receipts, withGst = true, category = null)
        assertEquals(listOf("Registration", "Accommodation"), payments.map { it.label })
        assertEquals(listOf(10_620L, 4_720L), payments.map { it.value })

        val roles = categorySlices(revenue, receipts, withGst = false, purpose = "registration")
        assertEquals("Paper author", roles.first().label)
        assertEquals(6_000L, roles.first().value)
    }

    private fun receipt(
        email: String,
        category: String,
        purpose: String,
        amount: Long,
        withGst: Long,
        paidAt: String,
    ) = RevenueReceipt(
        purpose = purpose,
        category = category,
        name = email,
        email = email,
        transactionId = "t-$purpose",
        amount = amount,
        gst = withGst - amount,
        amountWithGst = withGst,
        paidAt = paidAt,
    )
}
