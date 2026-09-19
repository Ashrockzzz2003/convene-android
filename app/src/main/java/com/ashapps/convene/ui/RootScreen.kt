package com.ashapps.convene.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.User
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.theme.GoogleBlue
import com.ashapps.convene.ui.theme.GoogleGreen
import com.ashapps.convene.ui.theme.GoogleRed
import com.ashapps.convene.ui.theme.GoogleYellow

@Composable
fun RootPlaceholder(
    session: ConveneSession,
    modifier: Modifier = Modifier,
) {
    val user by session.currentUser.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(ConveneSpacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        if (user == null) {
            WelcomePlaceholder(
                onSignIn = {
                    session.handleSignedIn(
                        User(email = "phase0@convene.local"),
                    )
                },
            )
        } else {
            HubPlaceholder(
                email = user?.email.orEmpty(),
                onSignOut = session::signOut,
            )
        }
    }
}

@Composable
private fun WelcomePlaceholder(
    onSignIn: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ConveneLogoDots()
        Spacer(Modifier.height(ConveneSpacing.lg))
        Text(
            text = "Convene",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(ConveneSpacing.sm))
        Text(
            text = "Conference operations, together.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(ConveneSpacing.xxl))
        Button(onClick = onSignIn) {
            Text("Sign In")
        }
    }
}

@Composable
private fun HubPlaceholder(
    email: String,
    onSignOut: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Hub placeholder",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(ConveneSpacing.sm))
        Text(
            text = email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(ConveneSpacing.xl))
        Button(onClick = onSignOut) {
            Text("Sign Out")
        }
    }
}

@Composable
private fun ConveneLogoDots() {
    val colors = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen)
    Row(horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
        colors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(ConveneSpacing.lg)
                    .background(color = color, shape = CircleShape),
            )
        }
    }
}
