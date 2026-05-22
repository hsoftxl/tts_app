package com.omnivoice.app.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omnivoice.app.data.*
import com.omnivoice.app.tts.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ShortBuffer

data class AppUiState(
    val isLoading: Boolean = false,
    val isSynthesizing: Boolean = false,
    val isPlaying: Boolean = false,
    val error: String? = null,
    val status: String = "就绪",
    val voiceConfig: VoiceConfig = VoiceConfig(),
    val templates: List<Template> = emptyList(),
    val audiobooks: List<Audiobook> = emptyList(),
    val scheduledTasks: List<ScheduledTask> = emptyList(),
    val currentScreen: Screen = Screen.HOME,
    val currentAudiobook: Audiobook? = null,
    val currentInputText: String = "",
    val isAudiobookMode: Boolean = false,
    val currentChapterIndex: Int = 0,
    val currentEngineType: TtsEngineType = TtsEngineType.SYSTEM_TTS,
    val availableEngineTypes: List<TtsEngineType> = TtsEngineType.values().toList(),
    val currentLanguage: String = "zh",
    val currentSpeakerId: Int = 0,
    val availableLanguages: List<TtsLanguage> = emptyList(),
    val availableSpeakers: List<TtsSpeaker> = emptyList(),
)

enum class Screen {
    HOME,
    AUDIOBOOK,
    TEMPLATES,
    SCHEDULED,
    SETTINGS,
    SSML_EDITOR
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()
    
    private val engineManager = TtsEngineManager(application)
    
    private var engineStateJob: kotlinx.coroutines.Job? = null
    
    init {
        loadInitialData()
        initializeCurrentEngine()
        observeEngineState()
    }
    
    private fun initializeCurrentEngine() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, status = "初始化中...") }
            
            val success = engineManager.initializeCurrentEngine()
            if (success) {
                _uiState.update {
                        it.copy(
                            isLoading = false,
                            status = "就绪",
                            currentEngineType = engineManager.currentEngineType.value
                        )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = engineManager.lastErrorMessage.value ?: "TTS 引擎初始化失败",
                        status = "初始化失败"
                    )
                }
            }
        }
    }
    
    private fun observeEngineState() {
        engineStateJob?.cancel()
        engineStateJob = viewModelScope.launch {
            engineManager.currentEngine
                .flatMapLatest { engine ->
                    engine?.state ?: emptyFlow()
                }
                .collect { state ->
                    when (state) {
                        is TtsEngineState.Ready -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isSynthesizing = false,
                                    isPlaying = false,
                                    status = "就绪",
                                    currentEngineType = engineManager.currentEngineType.value
                                )
                            }
                            refreshLanguageAndSpeakerLists()
                        }
                        is TtsEngineState.Loading -> {
                            _uiState.update { it.copy(isLoading = true, status = "初始化中...") }
                        }
                        is TtsEngineState.Synthesizing -> {
                            _uiState.update { it.copy(isSynthesizing = true, status = "正在合成...") }
                        }
                        is TtsEngineState.Playing -> {
                            _uiState.update { it.copy(isPlaying = true, status = "正在播放...") }
                        }
                        is TtsEngineState.Error -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isSynthesizing = false,
                                    isPlaying = false,
                                    error = state.message,
                                    status = "出错"
                                )
                            }
                        }
                        else -> {}
                    }
                }
        }
    }
    
    fun navigateTo(screen: Screen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }
    
    fun switchLanguage(lang: String) {
        viewModelScope.launch {
            val engine = engineManager.currentEngine.value
            if (engine != null) {
                engine.setLanguage(lang)
                _uiState.update {
                    it.copy(
                        currentLanguage = lang,
                        status = "语言已切换: $lang"
                    )
                }
                refreshSpeakerList(lang)
            } else {
                _uiState.update { it.copy(error = "引擎未初始化") }
            }
        }
    }
    
    fun switchSpeaker(speakerId: Int) {
        viewModelScope.launch {
            val engine = engineManager.currentEngine.value
            if (engine != null) {
                engine.setSpeaker(speakerId)
                _uiState.update {
                    it.copy(
                        currentSpeakerId = speakerId,
                        status = "音色已切换"
                    )
                }
            } else {
                _uiState.update { it.copy(error = "引擎未初始化") }
            }
        }
    }
    
    private fun refreshLanguageAndSpeakerLists() {
        val engine = engineManager.currentEngine.value
        if (engine != null) {
            _uiState.update {
                it.copy(
                    availableLanguages = engine.getSupportedLanguages(),
                    availableSpeakers = engine.getAvailableSpeakers()
                )
            }
            if (engine.getSupportedLanguages().isNotEmpty()) {
                val currentLang = engine.currentLanguage
                _uiState.update { it.copy(currentLanguage = currentLang) }
                refreshSpeakerList(currentLang)
            }
        }
    }
    
    private fun refreshSpeakerList(lang: String) {
        val engine = engineManager.currentEngine.value
        if (engine != null) {
            val speakers = engine.getAvailableSpeakers().filter { it.languageCode == lang }
            _uiState.update { it.copy(availableSpeakers = speakers) }
            if (speakers.isNotEmpty() && !speakers.any { it.id == _uiState.value.currentSpeakerId }) {
                switchSpeaker(speakers.first().id)
            }
        }
    }
    
    fun synthesize(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSynthesizing = true, status = "正在合成...") }
            try {
                val engine = engineManager.currentEngine.value
                if (engine != null) {
                    engine.synthesize(text)
                } else {
                    _uiState.update {
                        it.copy(
                            isSynthesizing = false,
                            error = "引擎未初始化",
                            status = "合成失败"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSynthesizing = false,
                        error = e.message ?: "合成失败",
                        status = "合成失败"
                    )
                }
            }
        }
    }
    
    fun stop() {
        viewModelScope.launch {
            val engine = engineManager.currentEngine.value
            engine?.stop()
            _uiState.update { it.copy(isSynthesizing = false, isPlaying = false, status = "已停止") }
        }
    }
    
    fun updateVoiceConfig(config: VoiceConfig) {
        viewModelScope.launch {
            val engine = engineManager.currentEngine.value
            engine?.setSpeed(config.speed)
            engine?.setPitch(config.pitch)
            _uiState.update { it.copy(voiceConfig = config) }
        }
    }
    
    fun updateInputText(text: String) {
        _uiState.update { it.copy(currentInputText = text) }
    }
    
    // ── 有声书方法桩 ──────────────────────
    fun playAudiobook(audiobook: Audiobook) {
        startAudiobook(audiobook)
    }

    fun createAudiobook(title: String, content: String) {
        viewModelScope.launch {
            val chapters = listOf(AudiobookChapter(id = System.currentTimeMillis(), title = "第1章", content = content))
            val book = Audiobook(
                id = System.currentTimeMillis(),
                title = title,
                author = "",
                chapters = chapters
            )
            addAudiobook(book)
        }
    }

    fun playAudiobookChapter(audiobook: Audiobook, chapterIndex: Int) {
        startAudiobook(audiobook, chapterIndex)
    }

    fun switchEngine(type: TtsEngineType) {
        viewModelScope.launch {
            val success = engineManager.switchEngine(type)
            if (!success) {
                val msg = engineManager.lastErrorMessage.value ?: "切换引擎失败"
                _uiState.update { it.copy(error = msg) }
            } else {
                // 切换成功，刷新 UI 状态
                _uiState.update {
                    it.copy(
                        error = null,
                        currentEngineType = engineManager.currentEngineType.value
                    )
                }
            }
        }
    }

    fun useTemplate(template: Template) {
        _uiState.update { it.copy(currentInputText = template.content, currentScreen = Screen.HOME) }
    }

    // ── 数据加载 ──────────────────────
    fun loadInitialData() {
        viewModelScope.launch {
            loadTemplates()
            loadAudiobooks()
            loadScheduledTasks()
        }
    }
    
    private fun loadTemplates() {
        viewModelScope.launch {
            val templates = TemplateManager.loadTemplates(getApplication())
            _uiState.update { it.copy(templates = templates) }
        }
    }
    
    fun addTemplate(template: Template) {
        viewModelScope.launch {
            TemplateManager.saveTemplate(getApplication(), template)
            loadTemplates()
        }
    }
    
    fun deleteTemplate(templateId: String) {
        viewModelScope.launch {
            TemplateManager.deleteTemplate(getApplication(), templateId)
            loadTemplates()
        }
    }
    
    private fun loadAudiobooks() {
        viewModelScope.launch {
            val audiobooks = AudiobookManager.loadAudiobooks(getApplication())
            _uiState.update { it.copy(audiobooks = audiobooks) }
        }
    }
    
    fun addAudiobook(audiobook: Audiobook) {
        viewModelScope.launch {
            AudiobookManager.saveAudiobook(getApplication(), audiobook)
            loadAudiobooks()
        }
    }
    
    fun deleteAudiobook(audiobookId: String) {
        viewModelScope.launch {
            AudiobookManager.deleteAudiobook(getApplication(), audiobookId)
            loadAudiobooks()
        }
    }
    
    fun startAudiobook(audiobook: Audiobook, chapterIndex: Int = 0) {
        _uiState.update {
            it.copy(
                currentAudiobook = audiobook,
                isAudiobookMode = true,
                currentChapterIndex = chapterIndex,
                currentScreen = Screen.AUDIOBOOK
            )
        }
    }
    
    private fun loadScheduledTasks() {
        viewModelScope.launch {
            val tasks = SchedulerManager.loadTasks(getApplication())
            _uiState.update { it.copy(scheduledTasks = tasks) }
        }
    }
    
    fun addScheduledTask(task: ScheduledTask) {
        viewModelScope.launch {
            SchedulerManager.saveTask(getApplication(), task)
            loadScheduledTasks()
        }
    }
    
    fun deleteScheduledTask(taskId: String) {
        viewModelScope.launch {
            SchedulerManager.deleteTask(getApplication(), taskId)
            loadScheduledTasks()
        }
    }
    
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
    
    override fun onCleared() {
        super.onCleared()
        engineStateJob?.cancel()
        engineManager.releaseAll()
    }
}
