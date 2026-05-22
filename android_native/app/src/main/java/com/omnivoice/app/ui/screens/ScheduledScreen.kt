package com.omnivoice.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.omnivoice.app.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledScreen(viewModel: AppViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("定时任务") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(com.omnivoice.app.viewmodel.Screen.HOME) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        },
        bottomBar = {
            BottomNavigationBar(
                currentScreen = uiState.currentScreen,
                onScreenSelected = { viewModel.navigateTo(it) }
            )
        }
    ) { paddingValues ->
        EmptyState(
            icon = Icons.Default.Schedule,
            title = "定时任务",
            description = "定时任务功能开发中，敬请期待！"
        )
    }
}
