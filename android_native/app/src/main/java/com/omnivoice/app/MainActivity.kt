package com.omnivoice.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.omnivoice.app.ui.screens.AudiobookScreen
import com.omnivoice.app.ui.screens.HomeScreen
import com.omnivoice.app.ui.screens.ScheduledScreen
import com.omnivoice.app.ui.screens.SSMLEditorScreen
import com.omnivoice.app.ui.screens.SettingsScreen
import com.omnivoice.app.ui.screens.TemplatesScreen
import com.omnivoice.app.ui.theme.OmniVoiceTheme
import com.omnivoice.app.viewmodel.AppViewModel
import com.omnivoice.app.viewmodel.Screen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OmniVoiceTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OmniVoiceApp()
                }
            }
        }
    }
}

@Composable
fun OmniVoiceApp(viewModel: AppViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    
    when (uiState.currentScreen) {
        Screen.HOME -> HomeScreen(viewModel)
        Screen.AUDIOBOOK -> AudiobookScreen(viewModel)
        Screen.TEMPLATES -> TemplatesScreen(viewModel)
        Screen.SCHEDULED -> ScheduledScreen(viewModel)
        Screen.SETTINGS -> SettingsScreen(viewModel)
        Screen.SSML_EDITOR -> SSMLEditorScreen(viewModel)
    }
}
