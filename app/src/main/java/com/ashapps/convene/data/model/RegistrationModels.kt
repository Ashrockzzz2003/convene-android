package com.ashapps.convene.data.model

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

enum class RegistrationStatus { PENDING, DONE }

data class RegistrationStay(
    val allotmentId: String,
    val roomId: String,
    val status: String = "CONFIRMED",
    val source: String = "PARTNER",
    val checkInAt: String? = null,
    val checkOutAt: String? = null,
)

data class Registration(
    val email: String,
    val name: String,
    val phone: String? = null,
    val category: String = "",
    val conferenceRole: ConferenceRole? = null,
    val status: RegistrationStatus = RegistrationStatus.PENDING,
    val transactionIds: List<String> = emptyList(),
    val stay: RegistrationStay? = null,
) {
    val resolvedRole: ConferenceRole?
        get() = conferenceRole ?: category.toRegistrationConferenceRole()

    val roleLabel: String
        get() = resolvedRole?.label() ?: category.ifBlank { "Unassigned" }
}

data class RevenueMoney(
    val payments: Int = 0,
    val amount: Long = 0,
    val gst: Long = 0,
    val amountWithGst: Long = 0,
) {
    fun taken(withGst: Boolean): Long = if (withGst) amountWithGst else amount
}

data class PurposeRevenue(
    val purpose: String,
    val money: RevenueMoney,
)

data class CategoryRevenue(
    val category: String,
    val money: RevenueMoney,
)

data class RevenueReceipt(
    val purpose: String,
    val category: String,
    val name: String,
    val email: String,
    val phone: String? = null,
    val transactionId: String,
    val amount: Long,
    val gst: Long,
    val amountWithGst: Long,
    val paidAt: String,
) {
    fun taken(withGst: Boolean): Long = if (withGst) amountWithGst else amount
}

data class ConferenceRevenue(
    val currency: String = "INR",
    val earned: RevenueMoney = RevenueMoney(),
    val byPurpose: List<PurposeRevenue> = emptyList(),
    val registrationByCategory: List<CategoryRevenue> = emptyList(),
    val receipts: List<RevenueReceipt> = emptyList(),
    val failed: RevenueMoney = RevenueMoney(),
)

data class RegistrationSyncReport(
    val pending: Int,
    val done: Int,
    val total: Int,
    val registrations: List<Registration>,
    val revenue: ConferenceRevenue? = null,
)

/** Partner feed categories are free text (“Paper Authors (ACM)”) and sometimes API enums. */
fun String.toRegistrationConferenceRole(): ConferenceRole? {
    val raw = trim()
    if (raw.isBlank()) return null
    raw.uppercase().replace('-', '_').replace(' ', '_').let { key ->
        ConferenceRole.entries.firstOrNull { it.name == key }?.let { return it }
    }
    val n = raw.lowercase()
        .replace("(acm)", " ")
        .replace("authors", "author")
        .replace(Regex("[/_,-]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    ConferenceRole.entries.firstOrNull { it.label().lowercase() == n }?.let { return it }
    ConferenceRole.entries.firstOrNull { it.name.lowercase().replace('_', ' ') == n }?.let { return it }
    return when {
        n.contains("paper author") -> ConferenceRole.PAPER_AUTHOR
        n.contains("keynote") -> ConferenceRole.KEYNOTE_SPEAKER
        n.contains("working group chair") -> ConferenceRole.WORKING_GROUP_CHAIR
        n.contains("working group") -> ConferenceRole.WORKING_GROUP
        n.contains("sponsorship") || n.contains("industry chair") -> ConferenceRole.SPONSORSHIP_INDUSTRY_CHAIR
        n.contains("outreach") || n.contains("social media") -> ConferenceRole.OUTREACH_SOCIAL_MEDIA_CHAIR
        n.contains("local organizing chair") -> ConferenceRole.LOCAL_ORGANIZING_CHAIR
        n.contains("local organizing") -> ConferenceRole.LOCAL_ORGANIZING_COMMITTEE
        n.contains("program chair") -> ConferenceRole.PROGRAM_CHAIR
        n.contains("publication") -> ConferenceRole.PUBLICATION_CHAIR
        n.contains("workshop chair") -> ConferenceRole.WORKSHOP_CHAIR
        n.contains("poster") -> ConferenceRole.POSTERS_CHAIR
        n.contains("website chair") -> ConferenceRole.WEBSITE_CHAIR
        n.contains("conference chair") -> ConferenceRole.CONFERENCE_CHAIR
        n.contains("steering") -> ConferenceRole.STEERING_COMMITTEE
        else -> null
    }
}

fun formatRupees(amount: Long): String {
    val format = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))
    format.maximumFractionDigits = 0
    format.currency = Currency.getInstance("INR")
    return format.format(amount)
}

fun purposeLabel(purpose: String): String = when (purpose.lowercase()) {
    "registration" -> "Registration"
    "accommodation" -> "Accommodation"
    "" -> "Other"
    else -> purpose.replaceFirstChar { it.uppercase() }
}

fun categoryDisplayLabel(category: String): String =
    category.toRegistrationConferenceRole()?.label() ?: category.ifBlank { "Unknown" }

fun RevenueReceipt.matches(purpose: String?, category: String?): Boolean {
    if (purpose != null && this.purpose != purpose) return false
    if (category != null && (this.category.ifBlank { "Unknown" }) != category) return false
    return true
}

fun List<RevenueReceipt>.takenSum(
    withGst: Boolean,
    purpose: String? = null,
    category: String? = null,
): Long = filter { it.matches(purpose, category) }.sumOf { it.taken(withGst) }

fun List<RevenueReceipt>.cumulativeByDay(
    withGst: Boolean,
    purpose: String? = null,
    category: String? = null,
): List<Long> {
    val byDay = linkedMapOf<String, Long>()
    filter { it.matches(purpose, category) }
        .sortedBy { it.paidAt }
        .forEach { receipt ->
            val day = receipt.paidAt.take(10)
            if (day.isNotBlank()) byDay[day] = (byDay[day] ?: 0L) + receipt.taken(withGst)
        }
    var running = 0L
    return byDay.values.map { amount ->
        running += amount
        running
    }
}

fun earningsCsv(receipts: List<RevenueReceipt>): String {
    val header = listOf(
        "name", "email", "phone", "category", "purpose",
        "transaction_id", "amount", "gst", "amount_with_gst", "paid_at",
    )
    val rows = receipts.map { receipt ->
        listOf(
            receipt.name,
            receipt.email,
            receipt.phone.orEmpty(),
            receipt.category,
            receipt.purpose,
            receipt.transactionId,
            receipt.amount.toString(),
            receipt.gst.toString(),
            receipt.amountWithGst.toString(),
            receipt.paidAt,
        ).joinToString(",") { value -> "\"${value.replace("\"", "\"\"")}\"" }
    }
    return (listOf(header.joinToString(",")) + rows).joinToString("\n")
}
