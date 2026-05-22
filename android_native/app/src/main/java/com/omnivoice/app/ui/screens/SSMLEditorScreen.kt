package com.omnivoice.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.omnivoice.app.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SSMLEditorScreen(viewModel: AppViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var (ssmlInput, setSsmlInput) = remember { mutableStateOf(TextFieldValue("")) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SSML 编辑器") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "SSML 编辑器",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "SSML（Speech Synthesis Markup Language）用于控制语音合成的各种参数",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            OutlinedTextField(
                value = ssmlInput,
                onValueChange = setSsmlInput,
                label = { Text("输入 SSML 或普通文本") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 250.dp),
                minLines = 8,
                maxLines = 20,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (ssmlInput.text.isNotBlank()) {
                            viewModel.synthesize(ssmlInput.text)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = ssmlInput.text.isNotBlank()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("合成")
                }
            }
            
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "提示",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "本应用当前使用 Android 系统 TTS 引擎，可能不完全支持 SSML 标签。你可以直接输入普通文本进行合成。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
