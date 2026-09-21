package com.ashapps.convene.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * Staff + account actions for vertical desks that do not sit under Hub.
 */
@Composable
fun RowScope.DeskChromeActions(
    onStaff: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
) {
    if (onStaff != null) {
        IconButton(onClick = onStaff) {
            Icon(Icons.Default.People, contentDescription = "Staff directory")
        }
    }
    if (onAccount != null) {
        IconButton(onClick = onAccount) {
            Icon(Icons.Default.Person, contentDescription = "Account")
        }
    }
}

/**
 * Material 3 Expressive root screen chrome:
 * [MediumFlexibleTopAppBar] that collapses on scroll, optional FAB.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConveneRootScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scheme = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = scheme.surface,
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                subtitle = subtitle?.let {
                    {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary,
                        )
                    }
                },
                actions = actions,
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.surface,
                    scrolledContainerColor = scheme.surfaceContainer,
                    titleContentColor = scheme.onSurface,
                    actionIconContentColor = scheme.onSurfaceVariant,
                ),
            )
        },
        floatingActionButton = floatingActionButton,
        content = content,
    )
}

/**
 * Material 3 Expressive detail / push screen chrome with back navigation.
 *
 * [title] should be a short navigation path (e.g. "Hub › Venue"), not the
 * entity name — that belongs in [DetailHeroHeader].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConveneDetailScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scheme = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = scheme.surface,
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        maxLines = 2,
                    )
                },
                subtitle = subtitle?.let {
                    {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary,
                            maxLines = 1,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = scheme.primary,
                        )
                    }
                },
                actions = actions,
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.surface,
                    scrolledContainerColor = scheme.surfaceContainer,
                    titleContentColor = scheme.onSurface,
                    navigationIconContentColor = scheme.primary,
                    actionIconContentColor = scheme.onSurfaceVariant,
                ),
            )
        },
        floatingActionButton = floatingActionButton,
        content = content,
    )
}

@Composable
fun ConveneCreateFab(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    enabled: Boolean = true,
) {
    FloatingActionButton(
        onClick = { if (enabled) onClick() },
        containerColor = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.aclDimmed(enabled),
        )
    }
}
