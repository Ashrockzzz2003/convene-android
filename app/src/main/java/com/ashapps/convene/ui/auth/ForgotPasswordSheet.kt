package com.ashapps.convene.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.ui.components.PrimaryButton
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
            .padding(ConveneSpacing.xl)
            .padding(bottom = ConveneSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.Start)) {
            Text("Cancel")
        }
        Text(
            text = "Reset password",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = Modifier.height(ConveneSpacing.lg))
        when (state.step) {
            ForgotPasswordStep.Email -> {
                TextField(
                    value = state.email,
                    onValueChange = viewModel::setEmail,
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(ConveneSpacing.lg))
                PrimaryButton(
                    title = "Send code",
                    onClick = viewModel::recover,
                    isLoading = state.isSubmitting,
                    enabled = state.canRecover,
                )
            }
            ForgotPasswordStep.Reset -> {
                TextField(
                    value = state.code,
                    onValueChange = viewModel::setCode,
                    label = { Text("Code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(ConveneSpacing.md))
                TextField(
                    value = state.newPassword,
                    onValueChange = viewModel::setNewPassword,
                    label = { Text("New password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(ConveneSpacing.lg))
                PrimaryButton(
                    title = "Update password",
                    onClick = viewModel::resetPassword,
                    isLoading = state.isSubmitting,
                    enabled = state.canReset,
                )
            }
            ForgotPasswordStep.Complete -> {
                Text("Password updated. You can sign in now.")
                Spacer(modifier = Modifier.height(ConveneSpacing.lg))
                PrimaryButton(title = "Done", onClick = onDismiss)
            }
        }
        state.errorMessage?.let {
            Spacer(modifier = Modifier.height(ConveneSpacing.sm))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}
