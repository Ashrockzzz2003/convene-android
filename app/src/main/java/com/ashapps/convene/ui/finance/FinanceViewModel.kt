package com.ashapps.convene.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules
import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.access.AccessRules.can
import com.ashapps.convene.access.AccessRules.canActOnFinanceReview
import com.ashapps.convene.access.AccessRules.canApproveProcurement
import com.ashapps.convene.access.AccessRules.canDispatchProcurement
import com.ashapps.convene.access.AccessRules.isGeneral
import com.ashapps.convene.access.AccessRules.isSuper
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.BillFileReplaceDraft
import com.ashapps.convene.data.model.BillUploadDraft
import com.ashapps.convene.data.model.FinanceBill
import com.ashapps.convene.data.model.FinanceProcurement
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.ProcurementDraft
import com.ashapps.convene.data.model.ProcurementSummary
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StageAssignee
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.service.EventService
import com.ashapps.convene.data.service.FinanceService
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.data.service.VenueService
import com.ashapps.convene.di.ConveneSession
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FinanceUiState(
    val procurements: List<FinanceProcurement> = emptyList(),
    val bills: List<FinanceBill> = emptyList(),
    val selectedProcurement: FinanceProcurement? = null,
    val selectedBill: FinanceBill? = null,
    val billVersions: List<FinanceBill> = emptyList(),
    val venues: List<Venue> = emptyList(),
    val events: List<HubEventItem> = emptyList(),
    val staff: List<StaffMember> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val uploading: Boolean = false,
    val errorMessage: String? = null,
    val canWrite: Boolean = false,
    val canApprove: Boolean = false,
    val canDispatch: Boolean = false,
    val canBillWrite: Boolean = false,
    val summary: ProcurementSummary? = null,
)

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val service: FinanceService,
    private val venueService: VenueService,
    private val eventService: EventService,
    private val staffService: StaffService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(FinanceUiState())
    val state: StateFlow<FinanceUiState> = _state.asStateFlow()

    private val financeOrgId = OrgCatalog.bySlug.getValue(OrgSlug.Finance)

    init {
        load()
        loadLookups()
    }

    /** True when the user can approve/reject the current open stage (or optional chip). */
    fun canActOnProcurement(item: FinanceProcurement?): Boolean {
        if (item == null) return false
        val user = session.currentUser.value ?: return false
        if (item.reviewers.isEmpty()) return user.canApproveProcurement(financeOrgId)
        return user.canActOnFinanceReview(item.reviewers)
    }

    fun canActOnBill(item: FinanceBill?): Boolean {
        if (item == null) return false
        val user = session.currentUser.value ?: return false
        if (item.reviewers.isEmpty()) return user.canApproveProcurement(financeOrgId)
        return user.canActOnFinanceReview(item.reviewers)
    }

    fun load() = viewModelScope.launch {
        refreshList()
    }

    fun loadProcurement(id: UUID) = viewModelScope.launch {
        refreshProcurement(id)
    }

    fun loadBill(id: UUID) = viewModelScope.launch {
        refreshBill(id)
    }

    fun createProcurement(draft: ProcurementDraft) = mutate {
        val created = service.createProcurement(draft)
        refreshList()
        refreshProcurement(created.id)
    }

    fun updateProcurement(id: UUID, draft: ProcurementDraft) = mutate {
        service.updateProcurement(id, draft)
        refreshList()
        refreshProcurement(id)
    }

    fun submitProcurement(id: UUID, assignees: List<StageAssignee>, optionalIds: List<UUID> = emptyList()) =
        mutate {
            service.submitProcurement(id, assignees, optionalIds)
            refreshList()
            refreshProcurement(id)
        }

    fun approveProcurement(id: UUID) = mutate {
        service.approveProcurement(id)
        refreshList()
        refreshProcurement(id)
    }

    fun dispatchProcurement(id: UUID, amountCents: Long) = mutate {
        service.dispatch(id, amountCents)
        refreshList()
        refreshProcurement(id)
    }

    fun undispatchProcurement(id: UUID, amountCents: Long) = mutate {
        service.undispatch(id, amountCents)
        refreshList()
        refreshProcurement(id)
    }

    fun rejectProcurement(id: UUID, reason: String) = mutate {
        service.rejectProcurement(id, reason)
        refreshList()
        refreshProcurement(id)
    }

    fun cancelProcurement(id: UUID) = mutate {
        service.cancelProcurement(id)
        refreshList()
        refreshProcurement(id)
    }

    fun addComment(procurementId: UUID, body: String) = mutate {
        service.addProcurementComment(
            procurementId,
            body,
            session.currentUser.value?.resolvedDisplayName ?: "You",
        )
        refreshProcurement(procurementId)
    }

    fun removeComment(procurementId: UUID, commentId: UUID) = mutate {
        service.removeProcurementComment(procurementId, commentId)
        refreshProcurement(procurementId)
    }

    fun uploadBill(draft: BillUploadDraft) = viewModelScope.launch {
        _state.update { it.copy(uploading = true, errorMessage = null) }
        try {
            service.uploadBill(draft)
            refreshList()
            refreshProcurement(draft.procurementId)
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t upload bill.") }
        } finally {
            _state.update { it.copy(uploading = false) }
        }
    }

    fun submitBill(id: UUID, assignees: List<StageAssignee>, optionalIds: List<UUID> = emptyList()) =
        mutate {
            service.submitBill(id, assignees, optionalIds)
            refreshList()
            refreshBill(id)
        }

    fun approveBill(id: UUID) = mutate {
        service.approveBill(id)
        refreshList()
        refreshBill(id)
    }

    fun rejectBill(id: UUID, reason: String) = mutate {
        service.rejectBill(id, reason)
        refreshList()
        refreshBill(id)
    }

    fun deleteBill(id: UUID) = mutate {
        service.deleteBill(id)
        refreshList()
    }

    fun replaceBillFile(draft: BillFileReplaceDraft) = viewModelScope.launch {
        _state.update { it.copy(uploading = true, errorMessage = null) }
        try {
            val next = service.replaceBillFile(draft)
            refreshList()
            refreshBill(next.id)
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t replace bill file.") }
        } finally {
            _state.update { it.copy(uploading = false) }
        }
    }

    fun staffForOrg(orgId: String?): List<StaffMember> {
        if (orgId.isNullOrBlank()) return _state.value.staff
        val slug = OrgCatalog.byOrgId[orgId]
        val vertical = when (slug) {
            OrgSlug.Hall -> Vertical.HALL
            OrgSlug.Pr -> Vertical.PR
            OrgSlug.Food -> Vertical.FOOD
            OrgSlug.Sponsor -> Vertical.SPONSOR
            OrgSlug.Transport -> Vertical.TRANSPORT
            OrgSlug.Accommodation -> Vertical.ACCOMMODATION
            OrgSlug.Finance -> Vertical.FINANCE
            OrgSlug.Design -> Vertical.DESIGN
            null -> null
        }
        return _state.value.staff.filter { member ->
            member.isGeneralAdmin || (vertical != null && vertical in member.verticals)
        }
    }

    fun eventsForVenue(venueId: UUID?): List<HubEventItem> {
        if (venueId == null) return emptyList()
        return _state.value.events.filter { it.event.venueId == venueId }
    }

    private suspend fun refreshList() {
        val user = session.currentUser.value
        _state.update {
            it.copy(
                loading = true,
                errorMessage = null,
                canWrite = user?.can(AccessRules.Perm.PROCUREMENT_WRITE, financeOrgId) == true ||
                    user?.isSuper() == true ||
                    user?.isGeneral() == true ||
                    (user?.memberships?.isNotEmpty() == true),
                canApprove = user?.canApproveProcurement(financeOrgId) == true,
                canDispatch = user?.canDispatchProcurement(financeOrgId) == true,
                canBillWrite = user?.can(AccessRules.Perm.BILL_WRITE, financeOrgId) == true ||
                    user?.isSuper() == true ||
                    user?.isGeneral() == true ||
                    (user?.memberships?.isNotEmpty() == true),
            )
        }
        try {
            val procurements = service.fetchProcurements()
            val bills = procurements.flatMap { it.bills }.ifEmpty { service.fetchBills() }
            val summary = runCatching { service.fetchSummary() }.getOrNull()
            _state.update {
                it.copy(
                    procurements = procurements,
                    bills = bills,
                    summary = summary,
                    loading = false,
                    selectedProcurement = it.selectedProcurement?.let { sel ->
                        mergeProcurement(sel, procurements.firstOrNull { p -> p.id == sel.id })
                    },
                    selectedBill = it.selectedBill?.let { sel ->
                        mergeBill(sel, bills.firstOrNull { b -> b.id == sel.id })
                    },
                )
            }
        } catch (error: ApiException) {
            _state.update { it.copy(loading = false, errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(loading = false, errorMessage = "Couldn’t load finance.") }
        }
    }

    private suspend fun refreshProcurement(id: UUID) {
        _state.update { it.copy(errorMessage = null) }
        try {
            val detail = service.fetchProcurement(id)
            _state.update {
                it.copy(
                    selectedProcurement = detail,
                    procurements = it.procurements.map { p -> if (p.id == id) detail else p }
                        .let { list -> if (list.any { p -> p.id == id }) list else list + detail },
                    bills = (it.bills.filter { b -> b.procurementId != id } + detail.bills)
                        .distinctBy { b -> b.id },
                )
            }
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t load procurement.") }
        }
    }

    private suspend fun refreshBill(id: UUID) {
        _state.update { it.copy(errorMessage = null) }
        try {
            val detail = service.fetchBill(id)
            val lineageId = detail.lineageId ?: detail.id
            val versions = runCatching { service.listBillVersions(lineageId) }.getOrDefault(emptyList())
            _state.update {
                it.copy(
                    selectedBill = detail,
                    billVersions = versions.ifEmpty { listOf(detail) },
                    bills = it.bills.map { b -> if (b.id == id) detail else b }
                        .let { list -> if (list.any { b -> b.id == id }) list else list + detail },
                )
            }
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t load bill.") }
        }
    }

    private fun loadLookups() = viewModelScope.launch {
        runCatching { venueService.fetchVenues() }.onSuccess { venues ->
            _state.update { it.copy(venues = venues) }
        }
        runCatching { eventService.fetchEvents() }.onSuccess { events ->
            _state.update { it.copy(events = events) }
        }
        runCatching { staffService.listMembers() }.onSuccess { staff ->
            _state.update { it.copy(staff = staff) }
        }
    }

    private fun mutate(block: suspend () -> Unit) = viewModelScope.launch {
        _state.update { it.copy(saving = true, errorMessage = null) }
        try {
            block()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(errorMessage = error.message) }
        } catch (error: IllegalStateException) {
            _state.update { it.copy(errorMessage = error.message) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Something went wrong.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    private fun mergeProcurement(
        selected: FinanceProcurement,
        fromList: FinanceProcurement?,
    ): FinanceProcurement {
        if (fromList == null) return selected
        return fromList.copy(
            comments = fromList.comments.ifEmpty { selected.comments },
            timeline = fromList.timeline.ifEmpty { selected.timeline },
            bills = fromList.bills.ifEmpty { selected.bills },
            reviewers = fromList.reviewers.ifEmpty { selected.reviewers },
            reviewSummary = fromList.reviewSummary ?: selected.reviewSummary,
        )
    }

    private fun mergeBill(selected: FinanceBill, fromList: FinanceBill?): FinanceBill {
        if (fromList == null) return selected
        return fromList.copy(
            reviewers = fromList.reviewers.ifEmpty { selected.reviewers },
            reviewSummary = fromList.reviewSummary ?: selected.reviewSummary,
        )
    }
}
