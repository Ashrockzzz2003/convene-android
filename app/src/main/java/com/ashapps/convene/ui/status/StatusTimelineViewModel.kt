package com.ashapps.convene.ui.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.StatusCategory
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.StatusTargetType
import com.ashapps.convene.data.model.StatusUpdateEntry
import com.ashapps.convene.data.service.StatusUpdateService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StatusTimelineUiState(val entries: List<StatusUpdateEntry> = emptyList(), val loading: Boolean = true)

@HiltViewModel class StatusTimelineViewModel @Inject constructor(private val service: StatusUpdateService) : ViewModel() {
    private val _state = MutableStateFlow(StatusTimelineUiState()); val state = _state.asStateFlow()
    private var target: StatusTarget? = null
    fun load(type: String, id: String) {
        target = StatusTarget(StatusTargetType.valueOf(type), UUID.fromString(id))
        refresh()
    }
    fun refresh() = target?.let { t ->
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            _state.update { it.copy(entries = service.list(t), loading = false) }
        }
    }
    fun create(message: String, category: StatusCategory = StatusCategory.INFO) = target?.let { t ->
        viewModelScope.launch {
            service.create(
                StatusUpdateEntry(
                    target = t,
                    message = message.trim(),
                    category = category,
                    authorName = "Convene desk",
                ),
            )
            refresh()
        }
    }
    fun delete(entry: StatusUpdateEntry) = target?.let { t ->
        viewModelScope.launch { service.delete(entry.id, t); refresh() }
    }
}
