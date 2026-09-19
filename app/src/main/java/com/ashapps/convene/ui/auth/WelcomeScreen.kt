package com.ashapps.convene.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashapps.convene.data.model.User
import com.ashapps.convene.ui.components.PrimaryButton
import com.ashapps.convene.ui.components.PrimaryButtonIconEdge
import com.ashapps.convene.ui.components.PulsingDottedLogo
import com.ashapps.convene.ui.theme.ConveneSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(
    onAuthenticated: (User) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSignIn by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = ConveneSpacing.xl)
                .padding(bottom = ConveneSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(1f))
            PulsingDottedLogo(diameter = 132.dp)
            Spacer(modifier = Modifier.height(ConveneSpacing.xl))
            Text(
                text = "Convene",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 36.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.weight(1f))
            PrimaryButton(
                title = "Sign In",
                onClick = { showSignIn = true },
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                iconEdge = PrimaryButtonIconEdge.Trailing,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showSignIn) {
        ModalBottomSheet(
            onDismissRequest = { showSignIn = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            SignInSheet(
                onAuthenticated = {
                    onAuthenticated(it)
                    showSignIn = false
                },
                onDismiss = { showSignIn = false },
            )
        }
    }
}
