package com.ashapps.convene.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.ui.components.ChoiceChips
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ThemeSettingsViewModel @Inject constructor(
    val prefs: ThemePreferences,
) : ViewModel()

@Composable
fun ThemeModePicker(
    modifier: Modifier = Modifier,
    viewModel: ThemeSettingsViewModel = hiltViewModel(),
) {
    val mode by viewModel.prefs.mode.collectAsStateWithLifecycle()
    Text("Theme", style = MaterialTheme.typography.titleMedium)
    ChoiceChips(
        options = ThemeMode.entries,
        selected = mode,
        onSelect = viewModel.prefs::setMode,
        label = {
            when (it) {
                ThemeMode.SYSTEM -> "System"
                ThemeMode.LIGHT -> "Light"
                ThemeMode.DARK -> "Dark"
            }
        },
        modifier = modifier,
    )
}
