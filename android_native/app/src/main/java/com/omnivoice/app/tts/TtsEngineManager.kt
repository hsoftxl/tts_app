package com.omnivoice.app.tts

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TtsEngineManager(private val context: Context) {

    private val availableEngines: MutableMap<TtsEngineType, TtsEngine> = mutableMapOf()

    private val _currentEngineType = MutableStateFlow(TtsEngineType.SYSTEM_TTS)
    val currentEngineType: StateFlow<TtsEngineType> = _currentEngineType.asStateFlow()

    private val _currentEngine = MutableStateFlow<TtsEngine?>(null)
    val currentEngine: StateFlow<TtsEngine?> = _currentEngine.asStateFlow()

    private val _lastErrorMessage = MutableStateFlow<String?>(null)
    val lastErrorMessage: StateFlow<String?> = _lastErrorMessage.asStateFlow()

    init {
        availableEngines[TtsEngineType.SYSTEM_TTS] = SystemTTSEngine()
    }

    suspend fun switchEngine(type: TtsEngineType): Boolean {
        // 已经是当前引擎且已初始化，直接返回
        if (_currentEngineType.value == type && _currentEngine.value != null) {
            return true
        }

        // 先创建并初始化新引擎，成功后再释放旧引擎
        val engine = getOrCreateEngine(type) ?: run {
            _lastErrorMessage.value = "无法创建引擎: ${type.displayName}"
            return false
        }

        val success = engine.initialize(context)
        if (success) {
            // 初始化成功，再释放旧引擎
            _currentEngine.value?.release()
            _currentEngineType.value = type
            _currentEngine.value = engine
        } else {
            val engineDetail = engine.lastErrorMessage
            _lastErrorMessage.value = if (engineDetail != null) {
                "切换引擎失败: $engineDetail"
            } else {
                "切换引擎失败: ${type.displayName}（模型文件缺失或损坏）"
            }
            // 初始化失败，清理新引擎
            engine.release()
        }
        return success
    }

    fun getAvailableEngineTypes(): List<TtsEngineType> {
        return TtsEngineType.values().toList()
    }

    suspend fun initializeCurrentEngine(): Boolean {
        val type = _currentEngineType.value
        val engine = getOrCreateEngine(type) ?: run {
            _lastErrorMessage.value = "无法创建引擎: ${type.displayName}"
            return false
        }

        if (_currentEngine.value == null) {
            if (engine.initialize(context)) {
                _currentEngine.value = engine
                return true
            }
            val engineDetail = engine.lastErrorMessage
            _lastErrorMessage.value = if (engineDetail != null) {
                "引擎初始化失败: $engineDetail"
            } else {
                "引擎初始化失败: ${type.displayName}"
            }
            return false
        }
        return true
    }

    fun releaseAll() {
        _currentEngine.value?.release()
        _currentEngine.value = null
    }

    private fun getOrCreateEngine(type: TtsEngineType): TtsEngine? {
        return availableEngines.getOrPut(type) {
            when (type) {
                TtsEngineType.SYSTEM_TTS -> SystemTTSEngine()
                TtsEngineType.SHARPA_KOKORO -> SherpaOnnxEngine()
            }
        }
    }
}