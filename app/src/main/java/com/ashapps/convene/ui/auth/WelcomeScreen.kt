package com.ashapps.convene.ui.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import com.ashapps.convene.ui.components.PrimaryButton
import com.ashapps.convene.ui.components.PrimaryButtonIconEdge
import com.ashapps.convene.ui.components.PulsingDottedLogo
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.theme.ThemeModePicker
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(
    onAuthenticated: (User) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSignIn by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val darkTheme = isSystemInDarkTheme()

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

    // Dark: keep atmosphere soft but avoid a washed mid-band that kills subtitle contrast.
    val gradient = if (darkTheme) {
        listOf(
            scheme.surface,
            scheme.surfaceContainerLow,
            scheme.surfaceContainer,
            scheme.surface,
        )
    } else {
        listOf(
            scheme.surface,
            scheme.primaryContainer.copy(alpha = 0.45f),
            scheme.secondaryContainer.copy(alpha = 0.35f),
            scheme.surface,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = gradient)),
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 48.dp, y = (-24).dp)
                .size(220.dp)
                .background(
                    scheme.primary.copy(alpha = if (darkTheme) 0.16f else 0.12f),
                    CircleShape,
                ),
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-48).dp, y = (-80).dp)
                .size(260.dp)
                .background(
                    scheme.tertiary.copy(alpha = if (darkTheme) 0.12f else 0.10f),
                    CircleShape,
                ),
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
                    color = if (darkTheme) {
                        scheme.surfaceContainerHighest
                    } else {
                        scheme.surface.copy(alpha = 0.72f)
                    },
                    shadowElevation = if (darkTheme) 6.dp else 0.dp,
                    modifier = if (darkTheme) {
                        Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.55f), CircleShape)
                    } else {
                        Modifier
                    },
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
                    // Prefer onSurface — dynamic dark greens wash out onSurfaceVariant.
                    color = scheme.onSurface.copy(alpha = if (darkTheme) 0.88f else 0.78f),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Venues, stay, transport, finance & design — one desk for the whole event.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface.copy(alpha = if (darkTheme) 0.72f else 0.68f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = ConveneSpacing.md),
                )
            }

            Spacer(Modifier.weight(1f))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = if (darkTheme) {
                    scheme.surfaceContainerHigh
                } else {
                    scheme.surfaceContainerHigh.copy(alpha = 0.92f)
                },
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
                        color = scheme.onSurface.copy(alpha = if (darkTheme) 0.78f else 0.72f),
                    )
                    ThemeModePicker()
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
        ConveneModalBottomSheet(
            onDismissRequest = { showSignIn = false },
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
