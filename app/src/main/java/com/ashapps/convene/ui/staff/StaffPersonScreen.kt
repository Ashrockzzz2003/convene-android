package com.ashapps.convene.ui.staff

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.StaffAllotment
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.label
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.service.StaffAllotmentService
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.ui.components.ConveneDetailScaffold
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailSecondaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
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

private const val StaffDemoPassword = "acmamrita"

data class StaffPersonUiState(
    val person: StaffMember? = null,
    val work: List<StaffAllotment> = emptyList(),
    val loading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class StaffPersonViewModel @Inject constructor(
    private val staff: StaffService,
    private val allotments: StaffAllotmentService,
) : ViewModel() {
    private val _state = MutableStateFlow(StaffPersonUiState())
    val state = _state.asStateFlow()
    private var userId: UUID? = null

    fun load(id: String) {
        userId = UUID.fromString(id)
        refresh()
    }

    fun refresh() = userId?.let { id ->
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val person = staff.getMember(id)
                val orgIds = person.memberships
                    .mapNotNull { OrgCatalog.orgIdFor(it.vertical) }
                    .ifEmpty {
                        if (person.isGeneralAdmin) OrgCatalog.bySlug.values.toList() else emptyList()
                    }
                    .distinct()
                val work = orgIds
                    .flatMap { orgId -> runCatching { allotments.listForOrg(orgId) }.getOrDefault(emptyList()) }
                    .filter { it.userId == id.toString() }
                    .distinctBy { it.id }
                _state.update { it.copy(person = person, work = work, loading = false) }
            } catch (error: ApiException) {
                _state.update { it.copy(loading = false, errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(loading = false, errorMessage = "Couldn’t load this person.") }
            }
        }
    }
}

@Composable
fun StaffPersonScreen(
    userId: String,
    onBack: () -> Unit,
    onWorkItem: (UUID) -> Unit,
    viewModel: StaffPersonViewModel = hiltViewModel(),
    staffViewModel: StaffViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val staffState by staffViewModel.state.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var showEdit by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    LaunchedEffect(userId) { viewModel.load(userId) }
    val person = state.person

    ConveneDetailScaffold(
        title = "People",
        onBack = onBack,
        subtitle = person?.name ?: "Person",
        onRefresh = viewModel::refresh,
        refreshing = state.loading,
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            state.errorMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Profile", "Work").forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = tab == index,
                            onClick = { tab = index },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                        ) { Text(label) }
                    }
                }
            }
            person?.let { member ->
                if (tab == 0) {
                    item {
                        DetailHeroCard {
                            DetailHeroHeader(
                                title = member.name,
                                overline = member.email,
                                status = member.category.name,
                                statusTone = StatusTone.Info,
                            )
                            member.phone?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodyLarge)
                            }
                            member.conferenceRole?.let {
                                Text(it.label(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    item { DetailSectionLabel("Memberships") }
                    items(member.memberships, key = { it.vertical.name }) { membership ->
                        Text(
                            "${membership.vertical.label()} · ${membership.role.name.lowercase()}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    if (member.memberships.isEmpty() && !member.isGeneralAdmin) {
                        item { EmptyState("No desk memberships.") }
                    }
                    if (member.demoPassword) {
                        item { DetailSectionLabel("Demo password") }
                        item {
                            DetailSecondaryAction(
                                title = "Copy login",
                                onClick = {
                                    clipboard.setText(
                                        AnnotatedString("Email: ${member.email}\nPassword: $StaffDemoPassword"),
                                    )
                                },
                            )
                        }
                        item {
                            DetailSecondaryAction(
                                title = "Email credentials",
                                onClick = {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_SENDTO,
                                            Uri.parse("mailto:${Uri.encode(member.email)}"),
                                        ).putExtra(Intent.EXTRA_SUBJECT, "Your Convene login")
                                            .putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Hi ${member.name},\n\nYour Convene account is ready.\n\nEmail: ${member.email}\nPassword: $StaffDemoPassword\n\nSign in and change your password when you can.",
                                            ),
                                    )
                                },
                            )
                        }
                    }
                    if (staffState.canWrite) {
                        item {
                            DetailSecondaryAction(title = "Edit person", onClick = { showEdit = true })
                        }
                    }
                } else {
                    item { DetailSectionLabel("Work · ${state.work.size}") }
                    items(state.work, key = { it.id }) { allotment ->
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
                    if (state.work.isEmpty()) item { EmptyState("No assignments on this person.") }
                }
            }
        }
    }
    if (showEdit && person != null) {
        ConveneModalBottomSheet(onDismissRequest = { showEdit = false }) {
            StaffEditorSheet(
                person,
                { showEdit = false },
                {
                    staffViewModel.save(it)
                    showEdit = false
                    viewModel.refresh()
                },
                null,
                canCreateGeneralAdmin = staffState.canCreateGeneralAdmin,
                canAssignOrgAdmin = staffState.canAssignOrgAdmin,
                writableVerticals = staffState.writableVerticals,
            )
        }
    }
}
