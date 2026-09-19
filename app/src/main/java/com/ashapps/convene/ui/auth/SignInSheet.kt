package com.ashapps.convene.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.User
import com.ashapps.convene.ui.components.FieldCard
import com.ashapps.convene.ui.components.FieldDivider
import com.ashapps.convene.ui.components.FieldRow
import com.ashapps.convene.ui.components.PrimaryButton
import com.ashapps.convene.ui.components.PrimaryButtonIconEdge
import com.ashapps.convene.ui.components.PulsingDottedLogo
import com.ashapps.convene.ui.theme.ConveneSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInSheet(
    onAuthenticated: (User) -> Unit,
    onDismiss: () -> Unit,
    viewModel: SignInViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val otpSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val forgotSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ConveneSpacing.xl)
            .padding(bottom = ConveneSpacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.Start)) {
            Text("Cancel")
        }
        PulsingDottedLogo(diameter = 92.dp)
        Spacer(modifier = Modifier.height(ConveneSpacing.lg))
        Text(
            text = "Sign In",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(ConveneSpacing.sm))
        Text(
            text = "Sign in with your email and password to use Convene.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(ConveneSpacing.xl))
        FieldCard {
            FieldRow(icon = Icons.Filled.Email) {
                TextField(
                    value = state.email,
                    onValueChange = viewModel::setEmail,
                    placeholder = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("email_field"),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    colors = transparentFieldColors(),
                )
            }
            FieldDivider()
            FieldRow(icon = Icons.Filled.Lock) {
                TextField(
                    value = state.password,
                    onValueChange = viewModel::setPassword,
                    placeholder = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_field"),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { viewModel.login(onAuthenticated) },
                    ),
                    colors = transparentFieldColors(),
                )
            }
        }
        TextButton(
            onClick = { viewModel.setForgotPassword(true) },
            modifier = Modifier.align(Alignment.Start),
        ) {
            androidx.compose.material3.Icon(Icons.Outlined.HelpOutline, contentDescription = null)
            Text("  Forgot password?")
        }
        state.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = ConveneSpacing.sm),
            )
        }
        Spacer(modifier = Modifier.height(ConveneSpacing.lg))
        PrimaryButton(
            title = "Sign In",
            onClick = { viewModel.login(onAuthenticated) },
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            iconEdge = PrimaryButtonIconEdge.Trailing,
            isLoading = state.isSubmitting,
            enabled = state.canSubmit,
            modifier = Modifier.testTag("sign_in_submit"),
        )
    }

    state.pendingChallenge?.let { challenge ->
        ModalBottomSheet(
            onDismissRequest = viewModel::clearChallenge,
            sheetState = otpSheetState,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            OtpSheet(
                challenge = challenge,
                onVerified = {
                    onAuthenticated(it)
                    viewModel.clearChallenge()
                },
                onDismiss = viewModel::clearChallenge,
            )
        }
    }

    if (state.showForgotPassword) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setForgotPassword(false) },
            sheetState = forgotSheetState,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            ForgotPasswordSheet(
                initialEmail = state.email,
                onDismiss = { viewModel.setForgotPassword(false) },
            )
        }
    }
}

@Composable
private fun transparentFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
)
