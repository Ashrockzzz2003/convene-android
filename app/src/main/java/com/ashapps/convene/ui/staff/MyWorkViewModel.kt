package com.ashapps.convene.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.StaffAllotment
import com.ashapps.convene.data.service.StaffAllotmentService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyWorkUiState(
    val items: List<StaffAllotment> = emptyList(),
    val loading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class MyWorkViewModel @Inject constructor(
    private val allotments: StaffAllotmentService,
) : ViewModel() {
    private val _state = MutableStateFlow(MyWorkUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, errorMessage = null) }
        try {
            _state.update {
                it.copy(items = allotments.listMine(), loading = false)
            }
        } catch (error: ApiException) {
            _state.update { it.copy(loading = false, errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(loading = false, errorMessage = "Couldn’t load your work.") }
        }
    }
}
