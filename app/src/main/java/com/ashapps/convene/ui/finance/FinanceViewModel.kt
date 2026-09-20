package com.ashapps.convene.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.BillDraft
import com.ashapps.convene.data.model.FinanceWorkflowStatus
import com.ashapps.convene.data.service.FinanceService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FinanceUiState(
    val procurements: List<com.ashapps.convene.data.model.FinanceProcurement> = emptyList(),
    val bills: List<com.ashapps.convene.data.model.FinanceBill> = emptyList(),
)

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val service: FinanceService,
) : ViewModel() {
    private val _state = MutableStateFlow(FinanceUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() = viewModelScope.launch {
        _state.value = FinanceUiState(service.fetchProcurements(), service.fetchBills())
    }

    fun createBill(draft: BillDraft) = viewModelScope.launch { service.createBill(draft); load() }
    fun updateBill(id: UUID, draft: BillDraft) = viewModelScope.launch { service.updateBill(id, draft); load() }
    fun cancelBill(id: UUID) = viewModelScope.launch { service.cancelBill(id); load() }

    fun updateProcurementStatus(id: UUID, status: FinanceWorkflowStatus) =
        viewModelScope.launch { service.updateProcurementStatus(id, status); load() }

    fun addComment(procurementId: UUID, body: String) = viewModelScope.launch {
        service.addProcurementComment(procurementId, body, "Finance Desk")
        load()
    }

    fun editComment(procurementId: UUID, commentId: UUID, body: String) = viewModelScope.launch {
        service.editProcurementComment(procurementId, commentId, body)
        load()
    }

    fun removeComment(procurementId: UUID, commentId: UUID) = viewModelScope.launch {
        service.removeProcurementComment(procurementId, commentId)
        load()
    }
}
