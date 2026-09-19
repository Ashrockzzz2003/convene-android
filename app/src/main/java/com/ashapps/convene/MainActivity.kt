package com.ashapps.convene

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ashapps.convene.di.ConveneSession
import com.ashapps.convene.ui.RootPlaceholder
import com.ashapps.convene.ui.theme.ConveneTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var session: ConveneSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ConveneTheme {
                RootPlaceholder(session = session)
            }
        }
    }
}
