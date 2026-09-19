package com.ashapps.convene.ui.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun AccountSheet(
    session: ConveneSession,
    onDismiss: () -> Unit,
) {
    val user by session.currentUser.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(ConveneSpacing.xl)
            .padding(bottom = ConveneSpacing.xxl),
    ) {
        Text("Account", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(ConveneSpacing.lg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(ConveneSpacing.md))
            Column {
                Text(
                    text = user?.resolvedDisplayName ?: "Convene user",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = user?.email.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(ConveneSpacing.xl))
        TextButton(
            onClick = {
                onDismiss()
                session.signOut()
            },
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(ConveneSpacing.sm))
            Text("Sign out", color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
            Text("Done")
        }
    }
}
