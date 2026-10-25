package com.ashapps.convene.ui.staff

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.canStaffWrite
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.StaffAllotment
import com.ashapps.convene.data.model.StaffAllotmentCreate
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.service.StaffAllotmentService
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.data.service.VenueService
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.ui.components.ChoiceChips
import com.ashapps.convene.ui.components.ConveneCreateFab
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.FormSheetColumn
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlacePeopleUiState(
    val allotments: List<StaffAllotment> = emptyList(),
    val members: List<StaffMember> = emptyList(),
    val orgId: String? = null,
    val canWrite: Boolean = false,
    val loading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class PlacePeopleViewModel @Inject constructor(
    private val allotments: StaffAllotmentService,
    private val staff: StaffService,
    private val venues: VenueService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(PlacePeopleUiState())
    val state = _state.asStateFlow()
    private var venueId: UUID? = null
    private var eventId: UUID? = null
    private var orgId: String? = null

    fun load(venueId: String?, eventId: String?, orgId: String?) {
        this.venueId = venueId?.let(UUID::fromString)
        this.eventId = eventId?.let(UUID::fromString)
        this.orgId = orgId
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, errorMessage = null) }
        try {
            val resolvedOrg = orgId
                ?: venueId?.let { venues.fetchVenueDetail(it).venue.orgId }
            val listed = when {
                eventId != null -> allotments.listForTarget("event", eventId!!)
                venueId != null -> allotments.listForVenue(venueId!!)
                !resolvedOrg.isNullOrBlank() -> allotments.listForOrg(resolvedOrg)
                else -> emptyList()
            }
            val members = staff.listMembers(orgId = resolvedOrg)
            val user = session.currentUser.value
            _state.update {
                it.copy(
                    allotments = listed,
                    members = members,
                    orgId = resolvedOrg,
                    canWrite = user?.canStaffWrite(resolvedOrg) == true,
                    loading = false,
                )
            }
        } catch (error: ApiException) {
            _state.update { it.copy(loading = false, errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(loading = false, errorMessage = "Couldn’t load people at this place.") }
        }
    }

    fun assign(userId: String, title: String) {
        val org = _state.value.orgId ?: return
        val targetType = when {
            eventId != null -> "event"
            venueId != null -> "venue"
            else -> return
        }
        val targetId = eventId ?: venueId ?: return
        viewModelScope.launch {
            try {
                allotments.create(
                    StaffAllotmentCreate(
                        orgId = org,
                        targetType = targetType,
                        targetId = targetId,
                        userId = userId,
                        title = title,
                    ),
                )
                refresh()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t assign this person.") }
            }
        }
    }
}

@Composable
fun PlacePeopleScreen(
    venueId: String?,
    eventId: String?,
    orgId: String?,
    onBack: () -> Unit,
    onPerson: (UUID) -> Unit,
    onWorkItem: (UUID) -> Unit,
    viewModel: PlacePeopleViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAssign by remember { mutableStateOf(false) }
    LaunchedEffect(venueId, eventId, orgId) { viewModel.load(venueId, eventId, orgId) }

    val assignedIds = state.allotments.mapNotNull { it.userId }.toSet()
    val memberIds = state.members.map { it.id.toString() }.toSet()
    val onAssignment = state.members.filter { it.id.toString() in assignedIds }
    val available = state.members.filterNot { it.id.toString() in assignedIds }
    val unlinked = state.allotments.filter { it.userId == null || it.userId !in memberIds }
    val canAssign = state.canWrite && state.orgId != null && (venueId != null || eventId != null)

    ConveneDetailScaffold(
        title = "People",
        onBack = onBack,
        subtitle = "On this place",
        onRefresh = viewModel::refresh,
        refreshing = state.loading,
        floatingActionButton = {
            if (canAssign) {
                ConveneCreateFab(
                    onClick = { showAssign = true },
                    contentDescription = "Assign",
                    icon = Icons.Default.Add,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            state.errorMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            item { DetailSectionLabel("On assignment · ${onAssignment.size}") }
            items(onAssignment, key = { it.id }) { member ->
                PersonRow(member.name, member.email) { onPerson(member.id) }
            }
            item { DetailSectionLabel("Available on desk · ${available.size}") }
            items(available, key = { it.id }) { member ->
                PersonRow(member.name, member.email) { onPerson(member.id) }
            }
            item { DetailSectionLabel("Unlinked assignments · ${unlinked.size}") }
            items(unlinked, key = { it.id }) { allotment ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onWorkItem(allotment.id) }
                        .padding(vertical = ConveneSpacing.sm),
                ) {
                    Text(allotment.title, style = MaterialTheme.typography.titleMedium)
                    TonalStatusChip(allotment.status.name.replace('_', ' '), allotment.status.tone())
                }
            }
            if (onAssignment.isEmpty() && available.isEmpty() && unlinked.isEmpty() && !state.loading) {
                item { EmptyState("Pick a venue or assign someone to this place.") }
            }
        }
    }
    if (showAssign) {
        ConveneModalBottomSheet(onDismissRequest = { showAssign = false }) {
            AssignPlaceSheet(
                members = state.members,
                onDismiss = { showAssign = false },
                onSave = { userId, title ->
                    viewModel.assign(userId, title)
                    showAssign = false
                },
            )
        }
    }
}

@Composable
private fun AssignPlaceSheet(
    members: List<StaffMember>,
    onDismiss: () -> Unit,
    onSave: (userId: String, title: String) -> Unit,
) {
    var staffId by remember { mutableStateOf(members.firstOrNull()?.id) }
    var title by remember { mutableStateOf("") }
    FormSheetColumn {
        Text("Assign", style = MaterialTheme.typography.headlineSmall)
        if (members.isNotEmpty()) {
            Text("Person", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = members,
                selected = members.firstOrNull { it.id == staffId } ?: members.first(),
                onSelect = { staffId = it.id },
                label = { it.name },
            )
        }
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") })
        Button(
            onClick = {
                val id = staffId ?: return@Button
                onSave(id.toString(), title.trim())
            },
            enabled = staffId != null && title.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Assign") }
        TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Cancel") }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun PersonRow(name: String, email: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = ConveneSpacing.sm),
    ) {
        Text(name, style = MaterialTheme.typography.titleMedium)
        Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
