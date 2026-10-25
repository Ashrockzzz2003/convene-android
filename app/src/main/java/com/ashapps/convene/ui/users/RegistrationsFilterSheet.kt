package com.ashapps.convene.ui.users

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.ConferenceRole
import com.ashapps.convene.data.model.RegistrationStatus
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.expressiveGroupShape
import com.ashapps.convene.ui.theme.ConveneSpacing

internal const val UNASSIGNED_ROLE_ID = "UNASSIGNED"

@Composable
fun RegistrationsFilterSheet(
    status: RegistrationStatus?,
    stay: StayFilter?,
    role: ConferenceRole?,
    unassignedOnly: Boolean,
    roleChoices: List<FilterChoice>,
    resultCount: Int,
    onStatus: (RegistrationStatus?) -> Unit,
    onStay: (StayFilter?) -> Unit,
    onRole: (String) -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
) {
    val active = status != null || stay != null || role != null || unassignedOnly
    val roleSelected = when {
        unassignedOnly -> UNASSIGNED_ROLE_ID
        role != null -> role.name
        else -> ""
    }
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(ConveneSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.lg),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Filters", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onClear, enabled = active) { Text("Clear") }
        }
        FilterSection("Status") {
            FilterChoiceRow(
                title = "All",
                selected = status == null,
                shape = expressiveGroupShape(0, 3),
                onClick = { onStatus(null) },
            )
            RegistrationStatus.entries.forEachIndexed { index, option ->
                FilterChoiceRow(
                    title = option.chipLabel(),
                    selected = status == option,
                    shape = expressiveGroupShape(index + 1, 3),
                    onClick = { onStatus(if (status == option) null else option) },
                )
            }
        }
        FilterSection("Stay") {
            val stayOptions = listOf(
                null to "Any",
                StayFilter.WITH to "With stay",
                StayFilter.WITHOUT to "No stay",
            )
            stayOptions.forEachIndexed { index, (value, title) ->
                FilterChoiceRow(
                    title = title,
                    selected = stay == value,
                    shape = expressiveGroupShape(index, stayOptions.size),
                    onClick = { onStay(if (stay == value) null else value) },
                )
            }
        }
        FilterSection("Conference role") {
            FilterChoiceRow(
                title = "All",
                selected = roleSelected.isEmpty(),
                shape = expressiveGroupShape(0, roleChoices.size + 1),
                onClick = { onRole("") },
            )
            roleChoices.forEachIndexed { index, choice ->
                FilterChoiceRow(
                    title = choice.label,
                    count = choice.count,
                    selected = roleSelected == choice.id,
                    shape = expressiveGroupShape(index + 1, roleChoices.size + 1),
                    onClick = { onRole(if (roleSelected == choice.id) "" else choice.id) },
                )
            }
        }
        DetailPrimaryAction(
            title = if (resultCount == 1) "Show 1 person" else "Show $resultCount people",
            onClick = onDone,
        )
    }
}

data class FilterChoice(
    val id: String,
    val label: String,
    val count: Int,
)

@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.xs)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = ConveneSpacing.xs),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), content = { content() })
    }
}

@Composable
private fun FilterChoiceRow(
    title: String,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    count: Int? = null,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = ConveneSpacing.lg, vertical = ConveneSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            if (count != null) {
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

internal fun RegistrationsUiState.activeFilterCount(): Int =
    (if (status != null) 1 else 0) +
        (if (stay != null) 1 else 0) +
        (if (role != null || unassignedOnly) 1 else 0)

internal fun RegistrationStatus.chipLabel(): String = when (this) {
    RegistrationStatus.PENDING -> "Pending"
    RegistrationStatus.DONE -> "Done"
}
