package com.ashapps.convene.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.AuthChallenge
import com.ashapps.convene.data.model.User
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.FieldCard
import com.ashapps.convene.ui.components.FieldRow
import com.ashapps.convene.ui.components.PrimaryButton
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun OtpSheet(
    challenge: AuthChallenge,
    onVerified: (User) -> Unit,
    onDismiss: () -> Unit,
    viewModel: OtpViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ConveneSpacing.xl)
            .padding(bottom = ConveneSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.Start),
            contentPadding = PaddingValues(horizontal = ConveneSpacing.sm, vertical = ConveneSpacing.xs),
        ) {
            Text("Cancel", style = MaterialTheme.typography.labelLarge)
        }

        AuthSheetHeader(
            title = "Verify code",
            subtitle = "Enter the 6-digit code sent to ${challenge.email}.",
        )

        Spacer(Modifier.height(ConveneSpacing.md))
        TonalStatusChip("Mock code · 123456", StatusTone.Info)

        Spacer(Modifier.height(ConveneSpacing.xl))

        FieldCard {
            FieldRow(icon = Icons.Filled.Pin, compact = true) {
                CompactAuthField(
                    value = state.code,
                    onValueChange = viewModel::setCode,
                    placeholder = "6-digit code",
                    testTag = "otp_field",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
            }
        }

        state.errorMessage?.let {
            Spacer(Modifier.height(ConveneSpacing.sm))
            DetailCallout(it)
        }

        Spacer(Modifier.height(ConveneSpacing.lg))

        PrimaryButton(
            title = "Verify",
            onClick = { viewModel.verify(challenge, onVerified) },
            isLoading = state.isSubmitting,
            enabled = state.canSubmit,
        )

        TextButton(onClick = { viewModel.resend(challenge) }) {
            Text(
                if (state.isResending) "Resending…" else "Resend code",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
