package com.ashapps.convene.ui.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.User
import com.ashapps.convene.ui.components.PrimaryButton
import com.ashapps.convene.ui.components.PrimaryButtonIconEdge
import com.ashapps.convene.ui.components.PulsingDottedLogo
import com.ashapps.convene.ui.theme.ConveneSpacing
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(
    onAuthenticated: (User) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSignIn by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        delay(40)
        visible = true
    }
    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "welcomeAlpha",
    )
    val contentScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.96f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "welcomeScale",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        scheme.surface,
                        scheme.primaryContainer.copy(alpha = 0.45f),
                        scheme.secondaryContainer.copy(alpha = 0.35f),
                        scheme.surface,
                    ),
                ),
            ),
    ) {
        // Soft ambient orbs for atmosphere (Dynamic Color aware)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 48.dp, y = (-24).dp)
                .size(220.dp)
                .background(scheme.primary.copy(alpha = 0.12f), CircleShape),
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-48).dp, y = (-80).dp)
                .size(260.dp)
                .background(scheme.tertiary.copy(alpha = 0.10f), CircleShape),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = ConveneSpacing.xl)
                .padding(bottom = ConveneSpacing.xl)
                .alpha(contentAlpha)
                .scale(contentScale),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surface.copy(alpha = 0.72f),
                    shadowElevation = 0.dp,
                ) {
                    Box(Modifier.padding(ConveneSpacing.lg), contentAlignment = Alignment.Center) {
                        PulsingDottedLogo(diameter = 132.dp)
                    }
                }
                Text(
                    text = "Convene",
                    style = MaterialTheme.typography.displayMediumEmphasized,
                    color = scheme.onSurface,
                )
                Text(
                    text = "Event ops, in one place.",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Venues, stay, transport, finance & PR — one desk for the whole event.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = ConveneSpacing.md),
                )
            }

            Spacer(Modifier.weight(1f))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = scheme.surfaceContainerHigh.copy(alpha = 0.92f),
            ) {
                Column(
                    Modifier.padding(ConveneSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
                ) {
                    Text(
                        text = "Ready when you are",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "Sign in with your Convene account to open the ops desk.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    PrimaryButton(
                        title = "Sign in",
                        onClick = { showSignIn = true },
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        iconEdge = PrimaryButtonIconEdge.Trailing,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(ConveneSpacing.sm))
        }
    }

    if (showSignIn) {
        ModalBottomSheet(
            onDismissRequest = { showSignIn = false },
            sheetState = sheetState,
            containerColor = scheme.surface,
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
