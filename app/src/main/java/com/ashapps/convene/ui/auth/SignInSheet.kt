package com.ashapps.convene.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.User
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.FieldCard
import com.ashapps.convene.ui.components.FieldDivider
import com.ashapps.convene.ui.components.FieldRow
import com.ashapps.convene.ui.components.PrimaryButton
import com.ashapps.convene.ui.components.PrimaryButtonIconEdge
import com.ashapps.convene.ui.components.PulsingDottedLogo
import com.ashapps.convene.ui.theme.ConveneSize
import com.ashapps.convene.ui.theme.ConveneSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInSheet(
    onAuthenticated: (User) -> Unit,
    onDismiss: () -> Unit,
    viewModel: SignInViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ConveneSpacing.xl)
            .padding(bottom = ConveneSpacing.xxl),
    ) {
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.Start),
            contentPadding = PaddingValues(horizontal = ConveneSpacing.sm, vertical = ConveneSpacing.xs),
        ) {
            Text("Cancel", style = MaterialTheme.typography.labelLarge)
        }

        AuthSheetHeader(
            title = "Welcome back",
            subtitle = "Sign in with your email and password to open Convene.",
        )

        Spacer(Modifier.height(ConveneSpacing.xl))

        FieldCard {
            FieldRow(icon = Icons.Filled.Email, compact = true) {
                CompactAuthField(
                    value = state.email,
                    onValueChange = viewModel::setEmail,
                    placeholder = "Email",
                    testTag = "email_field",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                )
            }
            FieldDivider()
            FieldRow(icon = Icons.Filled.Lock, compact = true) {
                CompactAuthField(
                    value = state.password,
                    onValueChange = viewModel::setPassword,
                    placeholder = "Password",
                    testTag = "password_field",
                    isPassword = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { viewModel.login(onAuthenticated) },
                    ),
                )
            }
        }

        Spacer(Modifier.height(ConveneSpacing.sm))

        TextButton(
            onClick = { viewModel.setForgotPassword(true) },
            modifier = Modifier.align(Alignment.Start),
            contentPadding = PaddingValues(
                horizontal = ConveneSpacing.sm,
                vertical = ConveneSpacing.xs,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.xs),
            ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                Text("Forgot password?", style = MaterialTheme.typography.labelLarge)
            }
        }

        state.errorMessage?.let { message ->
            Spacer(Modifier.height(ConveneSpacing.sm))
            DetailCallout(message)
        }

        Spacer(Modifier.height(ConveneSpacing.lg))

        PrimaryButton(
            title = "Sign in",
            onClick = { viewModel.login(onAuthenticated) },
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            iconEdge = PrimaryButtonIconEdge.Trailing,
            isLoading = state.isSubmitting,
            enabled = state.canSubmit,
            modifier = Modifier.testTag("sign_in_submit"),
        )
    }

    state.pendingChallenge?.let { challenge ->
        ConveneModalBottomSheet(
            onDismissRequest = viewModel::clearChallenge,
            containerColor = MaterialTheme.colorScheme.surface,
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
        ConveneModalBottomSheet(
            onDismissRequest = { viewModel.setForgotPassword(false) },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ForgotPasswordSheet(
                initialEmail = state.email,
                onDismiss = { viewModel.setForgotPassword(false) },
            )
        }
    }
}

@Composable
internal fun AuthSheetHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Box(Modifier.padding(ConveneSpacing.lg), contentAlignment = Alignment.Center) {
                PulsingDottedLogo(diameter = 72.dp)
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun CompactAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    isPassword: Boolean = false,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val transformation = when {
        !isPassword -> visualTransformation
        passwordVisible -> VisualTransformation.None
        else -> PasswordVisualTransformation()
    }
    val textStyle = MaterialTheme.typography.bodyMedium.copy(
        color = MaterialTheme.colorScheme.onSurface,
    )
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = textStyle,
            visualTransformation = transformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .weight(1f)
                .height(ConveneSize.fieldHeight)
                .testTag(testTag),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle,
                            color = placeholderColor,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (isPassword) {
            IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier
                    .size(40.dp)
                    .testTag("${testTag}_visibility"),
            ) {
                Icon(
                    imageVector = if (passwordVisible) {
                        Icons.Outlined.VisibilityOff
                    } else {
                        Icons.Outlined.Visibility
                    },
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
