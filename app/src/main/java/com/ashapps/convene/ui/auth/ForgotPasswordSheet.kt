package com.ashapps.convene.ui.auth

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.FieldCard
import com.ashapps.convene.ui.components.FieldDivider
import com.ashapps.convene.ui.components.FieldRow
import com.ashapps.convene.ui.components.PrimaryButton
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun ForgotPasswordSheet(
    initialEmail: String,
    onDismiss: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(initialEmail) { viewModel.setInitialEmail(initialEmail) }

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

        when (state.step) {
            ForgotPasswordStep.Email -> {
                AuthSheetHeader(
                    title = "Reset password",
                    subtitle = "We’ll send a verification code to your email.",
                )
                Spacer(Modifier.height(ConveneSpacing.xl))
                FieldCard {
                    FieldRow(icon = Icons.Filled.Email, compact = true) {
                        CompactAuthField(
                            value = state.email,
                            onValueChange = viewModel::setEmail,
                            placeholder = "Email",
                            testTag = "forgot_email_field",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        )
                    }
                }
                Spacer(Modifier.height(ConveneSpacing.lg))
                PrimaryButton(
                    title = "Send code",
                    onClick = viewModel::recover,
                    isLoading = state.isSubmitting,
                    enabled = state.canRecover,
                )
            }
            ForgotPasswordStep.Reset -> {
                AuthSheetHeader(
                    title = "Choose a new password",
                    subtitle = "Enter the code from your email, then set a new password.",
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
                            testTag = "forgot_code_field",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        )
                    }
                    FieldDivider()
                    FieldRow(icon = Icons.Filled.Lock, compact = true) {
                        CompactAuthField(
                            value = state.newPassword,
                            onValueChange = viewModel::setNewPassword,
                            placeholder = "New password",
                            testTag = "forgot_password_field",
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        )
                    }
                }
                Spacer(Modifier.height(ConveneSpacing.lg))
                PrimaryButton(
                    title = "Update password",
                    onClick = viewModel::resetPassword,
                    isLoading = state.isSubmitting,
                    enabled = state.canReset,
                )
            }
            ForgotPasswordStep.Complete -> {
                AuthSheetHeader(
                    title = "Password updated",
                    subtitle = "You’re all set. Sign in with your new password.",
                )
                Spacer(Modifier.height(ConveneSpacing.md))
                TonalStatusChip("Ready", StatusTone.Positive)
                Spacer(Modifier.height(ConveneSpacing.xl))
                PrimaryButton(title = "Done", onClick = onDismiss)
            }
        }

        state.errorMessage?.let {
            Spacer(Modifier.height(ConveneSpacing.sm))
            DetailCallout(it)
        }
    }
}
