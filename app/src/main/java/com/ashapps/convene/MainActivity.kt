package com.ashapps.convene

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.ashapps.convene.di.ConveneSession
import androidx.compose.foundation.isSystemInDarkTheme
import com.ashapps.convene.ui.RootScreen
import com.ashapps.convene.ui.theme.ConveneTheme
import com.ashapps.convene.ui.theme.ThemeMode
import com.ashapps.convene.ui.theme.ThemePreferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var session: ConveneSession

    @Inject
    lateinit var themePreferences: ThemePreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            session.restoreSession()
        }
        setContent {
            val themeMode by themePreferences.mode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            ConveneTheme(darkTheme = darkTheme) {
                val restoring by session.restoring.collectAsStateWithLifecycle()
                val user by session.currentUser.collectAsStateWithLifecycle()
                var hadSignedIn by remember { mutableStateOf(false) }

                // Tear down Activity-scoped ViewModels only after a real sign-out, then drop
                // cookies — never cancel an in-flight desk load during the next login.
                LaunchedEffect(user) {
                    if (user != null) {
                        hadSignedIn = true
                    } else if (hadSignedIn) {
                        viewModelStore.clear()
                        session.discardCredentials()
                        hadSignedIn = false
                    }
                }

                RootScreen(session = session, restoring = restoring)
            }
        }
    }
}
