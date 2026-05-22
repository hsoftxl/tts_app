package com.omnivoice.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.omnivoice.app.data.VoiceConfig
import com.omnivoice.app.tts.TtsLanguage
import com.omnivoice.app.tts.TtsSpeaker
import com.omnivoice.app.viewmodel.AppViewModel
import com.omnivoice.app.ui.screens.LanguageSelector
import com.omnivoice.app.ui.screens.SpeakerSelector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: AppViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var textInput by remember { mutableStateOf(TextFieldValue("")) }
    val context = LocalContext.current

    // Sync text from ViewModel when template is selected or text is set externally
    LaunchedEffect(uiState.currentInputText) {
        if (uiState.currentInputText.isNotEmpty() && textInput.text != uiState.currentInputText) {
            val newValue = TextFieldValue(
                text = uiState.currentInputText,
                selection = androidx.compose.ui.text.TextRange(uiState.currentInputText.length)
            )
            textInput = newValue
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OmniVoice TTS") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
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
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatusCard(
                status = uiState.status,
                isLoading = uiState.isLoading,
                isSynthesizing = uiState.isSynthesizing,
                isPlaying = uiState.isPlaying,
                isAudiobookMode = uiState.isAudiobookMode,
                engineType = uiState.currentEngineType
            )

            QuickActionsRow(
                onSSMLEditorClick = { viewModel.navigateTo(com.omnivoice.app.viewmodel.Screen.SSML_EDITOR) },
                onTemplateClick = { viewModel.navigateTo(com.omnivoice.app.viewmodel.Screen.TEMPLATES) }
            )

            OutlinedTextField(
                value = textInput,
                onValueChange = {
                    textInput = it
                    viewModel.updateInputText(it.text)
                },
                label = { Text(stringResource(com.omnivoice.app.R.string.enter_text)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                minLines = 4,
                maxLines = 12,
                enabled = !uiState.isSynthesizing && !uiState.isPlaying,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (textInput.text.isNotBlank()) {
                            viewModel.synthesize(textInput.text)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = textInput.text.isNotBlank() && !uiState.isSynthesizing && !uiState.isPlaying
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(com.omnivoice.app.R.string.synthesize))
                }

                Button(
                    onClick = { viewModel.stop() },
                    modifier = Modifier.weight(1f),
                    enabled = uiState.isSynthesizing || uiState.isPlaying,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(com.omnivoice.app.R.string.stop))
                }
            }

            QuickVoiceControls(
                voiceConfig = uiState.voiceConfig,
                onConfigChanged = { viewModel.updateVoiceConfig(it) },
                enabled = !uiState.isSynthesizing && !uiState.isPlaying
            )

            // ── 语言 & 音色选择 ───
            if (uiState.availableLanguages.isNotEmpty()) {
                LanguageSelector(
                    languages = uiState.availableLanguages,
                    currentLanguage = uiState.currentLanguage,
                    onLanguageSelected = { viewModel.switchLanguage(it) },
                    enabled = !uiState.isSynthesizing && !uiState.isPlaying
                )
            }

            if (uiState.availableSpeakers.isNotEmpty()) {
                SpeakerSelector(
                    speakers = uiState.availableSpeakers,
                    currentSpeakerId = uiState.currentSpeakerId,
                    onSpeakerSelected = { viewModel.switchSpeaker(it) },
                    enabled = !uiState.isSynthesizing && !uiState.isPlaying
                )
            }

            uiState.error?.let { error ->
                ErrorDialog(
                    error = error ?: stringResource(com.omnivoice.app.R.string.unknown_error),
                    onDismiss = { viewModel.clearError() }
                )
            }
        }
    }
}

@Composable
fun StatusCard(
    status: String,
    isLoading: Boolean,
    isSynthesizing: Boolean,
    isPlaying: Boolean,
    isAudiobookMode: Boolean = false,
    engineType: com.omnivoice.app.tts.TtsEngineType = com.omnivoice.app.tts.TtsEngineType.SYSTEM_TTS
) {
    val bgColor = when {
        isPlaying -> MaterialTheme.colorScheme.secondaryContainer
        isSynthesizing -> MaterialTheme.colorScheme.primaryContainer
        isLoading -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }

    val icon = when {
        isAudiobookMode -> Icons.Default.Book
        isLoading || isSynthesizing || isPlaying -> null
        else -> Icons.Default.CheckCircle
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isLoading || isSynthesizing || isPlaying) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 3.dp
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        isAudiobookMode -> "正在连播有声书..."
                        isPlaying -> "正在播放音频..."
                        isSynthesizing -> "正在合成语音..."
                        isLoading -> "正在初始化..."
                        else -> "准备就绪"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = engineType.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun QuickActionsRow(
    onSSMLEditorClick: () -> Unit,
    onTemplateClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickActionCard(
            icon = Icons.Default.Code,
            label = "SSML 编辑器",
            onClick = onSSMLEditorClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionCard(
            icon = Icons.Default.Description,
            label = "模板",
            onClick = onTemplateClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun QuickActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun QuickVoiceControls(
    voiceConfig: VoiceConfig,
    onConfigChanged: (VoiceConfig) -> Unit,
    enabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(com.omnivoice.app.R.string.voice_settings),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(com.omnivoice.app.R.string.speech_rate), style = MaterialTheme.typography.labelLarge)
                    Text(
                        "%.1f".format(voiceConfig.speed) + "x",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = voiceConfig.speed,
                    onValueChange = { onConfigChanged(voiceConfig.copy(speed = it)) },
                    valueRange = 0.5f..2.0f,
                    steps = 14,
                    enabled = enabled
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(com.omnivoice.app.R.string.pitch), style = MaterialTheme.typography.labelLarge)
                    Text(
                        "%.1f".format(voiceConfig.pitch) + "x",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = voiceConfig.pitch,
                    onValueChange = { onConfigChanged(voiceConfig.copy(pitch = it)) },
                    valueRange = 0.5f..2.0f,
                    steps = 14,
                    enabled = enabled
                )
            }
        }
    }
}
