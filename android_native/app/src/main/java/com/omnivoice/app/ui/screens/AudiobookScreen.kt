package com.omnivoice.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.omnivoice.app.data.Audiobook
import com.omnivoice.app.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiobookScreen(viewModel: AppViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var (titleInput, setTitleInput) = remember { mutableStateOf(TextFieldValue("")) }
    var (contentInput, setContentInput) = remember { mutableStateOf(TextFieldValue("")) }
    var (showCreateDialog, setShowCreateDialog) = remember { mutableStateOf(false) }
    var (selectedAudiobook, setSelectedAudiobook) = remember { mutableStateOf<Audiobook?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("有声书") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(com.omnivoice.app.viewmodel.Screen.HOME) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { setShowCreateDialog(true) }) {
                        Icon(Icons.Default.Add, contentDescription = "添加")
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
        if (uiState.audiobooks.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Book,
                title = "暂无有声书",
                description = "点击右上角添加按钮，创建你的第一本有声书"
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.audiobooks, key = { it.id }) { audiobook ->
                    AudiobookCard(
                        audiobook = audiobook,
                        isPlaying = uiState.isAudiobookMode && uiState.currentAudiobook?.id == audiobook.id,
                        currentChapterIndex = uiState.currentChapterIndex,
                        onPlay = { viewModel.playAudiobook(audiobook) },
                        onStop = { viewModel.stop() },
                        onSelect = { setSelectedAudiobook(audiobook) }
                    )
                }
            }
        }
        
        if (showCreateDialog) {
            CreateAudiobookDialog(
                titleInput = titleInput,
                onTitleChange = setTitleInput,
                contentInput = contentInput,
                onContentChange = setContentInput,
                onConfirm = {
                    if (titleInput.text.isNotBlank() && contentInput.text.isNotBlank()) {
                        viewModel.createAudiobook(titleInput.text, contentInput.text)
                        setShowCreateDialog(false)
                        setTitleInput(TextFieldValue(""))
                        setContentInput(TextFieldValue(""))
                    }
                },
                onDismiss = {
                    setShowCreateDialog(false)
                    setTitleInput(TextFieldValue(""))
                    setContentInput(TextFieldValue(""))
                }
            )
        }
        
        selectedAudiobook?.let { audiobook ->
            AudiobookDetailDialog(
                audiobook = audiobook,
                isPlaying = uiState.isAudiobookMode && uiState.currentAudiobook?.id == audiobook.id,
                currentChapterIndex = uiState.currentChapterIndex,
                onDismiss = { setSelectedAudiobook(null) },
                onPlayChapter = { chapterIndex ->
                    viewModel.playAudiobookChapter(audiobook, chapterIndex)
                },
                onStop = { viewModel.stop() }
            )
        }
    }
}

@Composable
fun AudiobookCard(
    audiobook: Audiobook,
    isPlaying: Boolean,
    currentChapterIndex: Int,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onSelect
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = audiobook.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = audiobook.author,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.Book,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            
            if (isPlaying) {
                val chapterTitle = audiobook.chapters.getOrNull(currentChapterIndex)?.title ?: ""
                Text(
                    text = "正在播放: $chapterTitle (${currentChapterIndex + 1}/${audiobook.chapters.size})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${audiobook.chapters.size} 个章节",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isPlaying) {
                        Button(
                            onClick = onStop,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "停止")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("停止")
                        }
                    } else {
                        Button(onClick = onPlay) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "播放")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("播放")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudiobookDetailDialog(
    audiobook: Audiobook,
    isPlaying: Boolean,
    currentChapterIndex: Int,
    onDismiss: () -> Unit,
    onPlayChapter: (Int) -> Unit,
    onStop: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(audiobook.title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "作者: ${audiobook.author}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                if (isPlaying && audiobook.chapters.getOrNull(currentChapterIndex) != null) {
                    val currentChapter = audiobook.chapters[currentChapterIndex]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "正在播放: ${currentChapter.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                
                Text(
                    text = "章节列表:",
                    style = MaterialTheme.typography.titleMedium
                )
                
                audiobook.chapters.forEachIndexed { index, chapter ->
                    val isCurrentPlaying = isPlaying && index == currentChapterIndex
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = if (isCurrentPlaying) {
                            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        } else {
                            CardDefaults.cardColors()
                        },
                        onClick = { onPlayChapter(index) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}. ${chapter.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCurrentPlaying) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (isCurrentPlaying) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = "正在播放",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        },
        confirmButton = {
            if (isPlaying) {
                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("停止播放")
                }
            }
        }
    )
}

@Composable
fun CreateAudiobookDialog(
    titleInput: TextFieldValue,
    onTitleChange: (TextFieldValue) -> Unit,
    contentInput: TextFieldValue,
    onContentChange: (TextFieldValue) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("创建有声书") },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = onTitleChange,
                    label = { Text("书名") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )
                
                OutlinedTextField(
                    value = contentInput,
                    onValueChange = onContentChange,
                    label = { Text("内容（用空行分隔章节）") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp),
                    minLines = 6,
                    maxLines = 20
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = titleInput.text.isNotBlank() && contentInput.text.isNotBlank()
            ) {
                Text("创建")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
