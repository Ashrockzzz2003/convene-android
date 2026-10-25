package com.ashapps.convene.ui.staff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.canStaffWrite
import com.ashapps.convene.access.AccessRules.isGeneral
import com.ashapps.convene.access.AccessRules.isSuper
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.StaffAllotment
import com.ashapps.convene.data.model.StaffAllotmentPatch
import com.ashapps.convene.data.model.WorkStatus
import com.ashapps.convene.data.remote.toStatusTargetType
import com.ashapps.convene.data.service.StaffAllotmentService
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSecondaryAction
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WorkItemUiState(
    val item: StaffAllotment? = null,
    val canWrite: Boolean = false,
    val canChangeStatus: Boolean = false,
    val loading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class WorkItemViewModel @Inject constructor(
    private val service: StaffAllotmentService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(WorkItemUiState())
    val state = _state.asStateFlow()
    private var itemId: UUID? = null

    fun load(id: String) {
        itemId = UUID.fromString(id)
        refresh()
    }

    fun refresh() = itemId?.let { id ->
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val item = service.get(id)
                val user = session.currentUser.value
                val write = user?.canStaffWrite(item.orgId) == true ||
                    user?.isSuper() == true ||
                    user?.isGeneral() == true
                val assignee = item.userId != null && item.userId == user?.id
                _state.update {
                    it.copy(
                        item = item,
                        canWrite = write,
                        canChangeStatus = write || assignee,
                        loading = false,
                    )
                }
            } catch (error: ApiException) {
                _state.update { it.copy(loading = false, errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(loading = false, errorMessage = "Couldn’t load this assignment.") }
            }
        }
    }

    fun setStatus(status: WorkStatus) = itemId?.let { id ->
        viewModelScope.launch {
            try {
                service.update(id, StaffAllotmentPatch(status = status))
                refresh()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t update status.") }
            }
        }
    }

    fun saveDetails(title: String, description: String?) = itemId?.let { id ->
        viewModelScope.launch {
            try {
                service.update(id, StaffAllotmentPatch(title = title, description = description))
                refresh()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t save details.") }
            }
        }
    }
}

@Composable
fun WorkItemScreen(
    id: String,
    onBack: () -> Unit,
    onStatus: (type: String, id: String) -> Unit = { _, _ -> },
    viewModel: WorkItemViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showEdit by remember { mutableStateOf(false) }
    LaunchedEffect(id) { viewModel.load(id) }
    val item = state.item

    ConveneDetailScaffold(
        title = "Work",
        onBack = onBack,
        subtitle = item?.targetType?.replace('_', ' ') ?: "Assignment",
        onRefresh = viewModel::refresh,
        refreshing = state.loading,
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            state.errorMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            if (item == null && !state.loading) {
                item { EmptyState("This assignment could not be found.") }
            }
            item?.let { work ->
                item {
                    DetailHeroCard {
                        DetailHeroHeader(
                            title = work.title,
                            overline = work.targetType.replace('_', ' '),
                            status = work.status.name.replace('_', ' '),
                            statusTone = work.status.tone(),
                        )
                        work.description?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if (state.canChangeStatus) {
                    when (work.status) {
                        WorkStatus.UPCOMING, WorkStatus.AT_RISK -> item {
                            DetailPrimaryAction("Start", onClick = { viewModel.setStatus(WorkStatus.ONGOING) })
                        }
                        WorkStatus.ONGOING -> item {
                            DetailPrimaryAction("Mark done", onClick = { viewModel.setStatus(WorkStatus.COMPLETED) })
                        }
                        WorkStatus.COMPLETED, WorkStatus.CANCELLED -> item {
                            DetailPrimaryAction("Reopen", onClick = { viewModel.setStatus(WorkStatus.UPCOMING) })
                        }
                    }
                }
                if (state.canWrite) {
                    item { DetailSecondaryAction("Edit details", onClick = { showEdit = true }) }
                    if (work.status != WorkStatus.CANCELLED && work.status != WorkStatus.COMPLETED) {
                        item {
                            DetailSecondaryAction(
                                title = "Cancel work",
                                onClick = { viewModel.setStatus(WorkStatus.CANCELLED) },
                                critical = true,
                            )
                        }
                    }
                }
                item {
                    DetailSecondaryAction(
                        title = "Status updates",
                        onClick = {
                            onStatus(work.targetType.toStatusTargetType().name, work.targetId.toString())
                        },
                    )
                }
            }
        }
    }
    if (showEdit && item != null) {
        ConveneModalBottomSheet(onDismissRequest = { showEdit = false }) {
            var title by remember(item.id) { mutableStateOf(item.title) }
            var description by remember(item.id) { mutableStateOf(item.description.orEmpty()) }
            FormSheetColumn {
                Text("Edit details", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") })
                OutlinedTextField(
                    description,
                    { description = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Description") },
                    minLines = 2,
                )
                DetailPrimaryAction(
                    title = "Save",
                    onClick = {
                        viewModel.saveDetails(title.trim(), description.trim().ifBlank { null })
                        showEdit = false
                    },
                )
            }
        }
    }
}

internal fun WorkStatus.tone(): StatusTone = when (this) {
    WorkStatus.COMPLETED -> StatusTone.Positive
    WorkStatus.ONGOING -> StatusTone.Info
    WorkStatus.AT_RISK -> StatusTone.Critical
    WorkStatus.UPCOMING -> StatusTone.Neutral
    WorkStatus.CANCELLED -> StatusTone.Critical
}
