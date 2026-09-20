package com.ashapps.convene

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.ui.RootScreen
import com.ashapps.convene.ui.theme.ConveneTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var session: ConveneSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            session.restoreSession()
        }
        setContent {
            ConveneTheme {
                val restoring by session.restoring.collectAsStateWithLifecycle()
                RootScreen(session = session, restoring = restoring)
            }
        }
    }
}
