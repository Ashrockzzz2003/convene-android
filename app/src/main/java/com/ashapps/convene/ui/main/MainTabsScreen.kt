package com.ashapps.convene.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.navigation.FinanceHome
import com.ashapps.convene.navigation.HubHome
import com.ashapps.convene.navigation.MainTab
import com.ashapps.convene.navigation.PrHome
import com.ashapps.convene.navigation.StayHome
import com.ashapps.convene.navigation.TransportHome

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabsScreen(
    session: ConveneSession,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.Hub) }
    var showAccount by remember { mutableStateOf(false) }
    val accountSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val hubStack = rememberNavBackStack(HubHome)
    val transportStack = rememberNavBackStack(TransportHome)
    val stayStack = rememberNavBackStack(StayHome)
    val financeStack = rememberNavBackStack(FinanceHome)
    val prStack = rememberNavBackStack(PrHome)

    val currentStack = when (selectedTab) {
        MainTab.Hub -> hubStack
        MainTab.Transport -> transportStack
        MainTab.Stay -> stayStack
        MainTab.Finance -> financeStack
        MainTab.PR -> prStack
    }

    NavigationSuiteScaffold(
        modifier = modifier,
        navigationSuiteItems = {
            MainTab.entries.forEach { tab ->
                item(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    icon = { Icon(tab.icon, contentDescription = tab.title) },
                    label = { Text(tab.title) },
                )
            }
        },
    ) {
        NavDisplay(
            backStack = currentStack,
            onBack = { currentStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<HubHome> {
                    TabPlaceholder(
                        title = "Hub",
                        actions = {
                            IconButton(onClick = { /* Phase 3 Staff */ }) {
                                Icon(Icons.Filled.People, contentDescription = "Staff directory")
                            }
                            IconButton(onClick = { showAccount = true }) {
                                Icon(Icons.Filled.AccountCircle, contentDescription = "Account")
                            }
                        },
                    )
                }
                entry<TransportHome> { TabPlaceholder(title = "Transport") }
                entry<StayHome> { TabPlaceholder(title = "Stay") }
                entry<FinanceHome> { TabPlaceholder(title = "Finance") }
                entry<PrHome> { TabPlaceholder(title = "PR") }
            },
        )
    }

    if (showAccount) {
        ModalBottomSheet(
            onDismissRequest = { showAccount = false },
            sheetState = accountSheetState,
        ) {
            AccountSheet(
                session = session,
                onDismiss = { showAccount = false },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabPlaceholder(
    title: String,
    actions: @Composable () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                actions = { actions() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$title coming next",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
