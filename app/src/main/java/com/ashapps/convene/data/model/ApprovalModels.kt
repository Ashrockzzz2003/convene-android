package com.ashapps.convene.data.model

import java.util.UUID

/** Shared approval-engine chip kinds (poster + procurement). */
enum class ApprovalReviewerKind {
    PR_ADMIN,
    MANDATORY,
    OPTIONAL,
    UNKNOWN,
    ;

    val isMandatoryLike: Boolean
        get() = this == PR_ADMIN || this == MANDATORY

    val isOptionalLike: Boolean
        get() = this == OPTIONAL || this == UNKNOWN
}

enum class ApprovalDecisionStatus {
    PENDING,
    APPROVED,
    REJECTED,
}

data class ApprovalReviewer(
    val userId: UUID,
    val name: String,
    val email: String? = null,
    val kind: ApprovalReviewerKind,
    val status: ApprovalDecisionStatus,
    val reason: String? = null,
    val decidedAt: Long? = null,
    val orgSlug: String? = null,
    val roleName: String? = null,
    val stage: Int? = null,
)

/**
 * Flexible summary for poster (`pr_admin_*`) and procurement (`current_stage`, …).
 * UI reads via [needsMandatoryHint] / [mandatoryHintLabel].
 */
data class ApprovalReviewSummary(
    val prAdminApprovalRequired: Boolean? = null,
    val prAdminApproved: Boolean? = null,
    val currentStage: Int? = null,
    val mandatoryDone: Boolean? = null,
    val financeApproved: Boolean? = null,
    val verticalSkipped: Boolean? = null,
) {
    fun needsMandatoryHint(): Boolean {
        if (prAdminApprovalRequired == true && prAdminApproved != true) return true
        if (mandatoryDone == false) return true
        if (financeApproved == false) return true
        return false
    }

    fun mandatoryHintLabel(): String = when {
        prAdminApprovalRequired == true && prAdminApproved != true -> "Needs Design admin approval"
        financeApproved == false -> "Needs finance approval"
        mandatoryDone == false && currentStage != null -> "Needs stage $currentStage approval"
        mandatoryDone == false -> "Needs mandatory approval"
        else -> "Needs approval"
    }
}
