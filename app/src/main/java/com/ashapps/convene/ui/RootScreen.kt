package com.ashapps.convene.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.ui.auth.WelcomeScreen
import com.ashapps.convene.ui.main.MainTabsScreen

@Composable
fun RootScreen(
    session: ConveneSession,
    restoring: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val user by session.currentUser.collectAsStateWithLifecycle()
    when {
        restoring && user == null -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        user == null -> {
            WelcomeScreen(
                onAuthenticated = session::handleSignedIn,
                modifier = modifier,
            )
        }
        else -> {
            MainTabsScreen(session = session, modifier = modifier)
        }
    }
}

/** Kept for any transitional references; prefer [RootScreen]. */
@Composable
fun RootPlaceholder(
    session: ConveneSession,
    modifier: Modifier = Modifier,
) {
    RootScreen(session = session, modifier = modifier)
}
